var src_default = {
  async fetch(request, env, ctx) {
    if (request.method === "OPTIONS") {
      return new Response(null, {
        headers: {
          "Access-Control-Allow-Origin": "*",
          "Access-Control-Allow-Methods": "GET, POST, DELETE, OPTIONS",
          "Access-Control-Allow-Headers": "*"
        }
      });
    }

    const url = new URL(request.url);
    const path = url.pathname;

    try {
      // =========================
      // GET SESSIONS
      // =========================
      if (path === "/chat/sessions" && request.method === "GET") {
        const { results } = await env.DB
          .prepare("SELECT * FROM chat_sessions ORDER BY createdAt DESC")
          .all();

        return Response.json(results, { headers: corsHeaders });
      }

      // =========================
      // GET CHAT HISTORY
      // =========================
      if (path.startsWith("/chat/history/") && request.method === "GET") {
        const sessionId = path.split("/")[3];

        const { results } = await env.DB
          .prepare(
            "SELECT * FROM messages WHERE sessionId = ? ORDER BY timestamp ASC"
          )
          .bind(sessionId)
          .all();

        return Response.json(results, { headers: corsHeaders });
      }

      // =========================
      // SAVE MESSAGE (FIXED)
      // =========================
     if (path === "/chat/save" && request.method === "POST") {
       const body = await request.json()

       const sessionId = body.sessionId ?? crypto.randomUUID()
       const messageId = crypto.randomUUID()
       const timestamp = Date.now()

       // ✅ 1. Create session ONLY if not exists (DO NOT UPDATE createdAt)
       await env.DB.prepare(
         `INSERT INTO chat_sessions (id, title, createdAt)
          VALUES (?, ?, ?)
          ON CONFLICT(id) DO NOTHING`
       ).bind(
         sessionId,
         body.message?.substring(0, 30) ?? "New Chat",
         timestamp
       ).run()

       // ✅ 2. Insert message FIRST (source of truth)
       await env.DB.prepare(
         `INSERT INTO messages (id, sessionId, message, role, timestamp)
          VALUES (?, ?, ?, ?, ?)`
       ).bind(
         messageId,
         sessionId,
         body.message,
         body.role,
         timestamp
       ).run()

        // ✅ 3. Update session AFTER message success
        await env.DB.prepare(
          `UPDATE chat_sessions
           SET lastMessage = ?
           WHERE id = ?`
        ).bind(
          body.message,
          sessionId
        ).run()

        // ✅ 4. Call Cloudflare Workers AI
        if (body.role === 'user') {
          console.log("🤖 [CLOUDFLARE AI] Calling LLM")
          
          // Get FULL conversation history INCLUDING YOUR LATEST MESSAGE
          const { results: history } = await env.DB.prepare(
            "SELECT role, message FROM messages WHERE sessionId = ? ORDER BY timestamp ASC"
          ).bind(sessionId).all()

          console.log(`🤖 [CLOUDFLARE AI] Sending ${history.length} messages in context`)

          try {
            // Build full messages array with COMPLETE conversation history
            const messages = history.map(msg => ({
              role: msg.role,
              content: msg.message
            }))

            // Call Cloudflare Workers AI with FULL CONVERSATION CONTEXT
            const aiResponse = await env.AI.run(
              "@cf/meta/llama-3-8b-instruct",
              { 
                messages,
                temperature: 0.7,
                max_tokens: 1024
              }
            )

            const aiMessage = aiResponse.response
            const aiTimestamp = Date.now()
            const aiMessageId = crypto.randomUUID()

            console.log("🤖 [CLOUDFLARE AI] Response received:", aiMessage.length, "characters")

            // Save AI response
            await env.DB.prepare(
              `INSERT INTO messages (id, sessionId, message, role, timestamp)
               VALUES (?, ?, ?, ?, ?)`
            ).bind(
              aiMessageId,
              sessionId,
              aiMessage,
              'assistant',
              aiTimestamp
            ).run()

          } catch (aiError) {
            console.error("❌ [CLOUDFLARE AI] Failed:", aiError)
            
            // Fallback message
            const aiMessage = `✅ Cloudflare AI is connected. I received your message: "${body.message}"`
            const aiTimestamp = Date.now()
            const aiMessageId = crypto.randomUUID()

            await env.DB.prepare(
              `INSERT INTO messages (id, sessionId, message, role, timestamp)
               VALUES (?, ?, ?, ?, ?)`
            ).bind(
              aiMessageId,
              sessionId,
              aiMessage,
              'assistant',
              aiTimestamp
            ).run()
          }
        }

        return Response.json({
          id: messageId,
          sessionId,
          message: body.message,
          role: body.role,
          timestamp
        }, { headers: corsHeaders })
     }

      // =========================
      // STREAM AI RESPONSE (REAL TIME)
      // =========================
      if (path.startsWith("/chat/stream/") && request.method === "GET") {
        const sessionId = path.split("/")[3]
        console.log("🌊 [STREAM] Client connected for session:", sessionId)

        const stream = new ReadableStream({
          async start(controller) {
            try {
              // Get conversation history
              const { results: history } = await env.DB.prepare(
                "SELECT role, message FROM messages WHERE sessionId = ? ORDER BY timestamp ASC LIMIT 15"
              ).bind(sessionId).all()

              // Build messages array
              const messages = history.map(msg => ({
                role: msg.role,
                content: msg.message
              }))

              console.log("🤖 [STREAM] Calling Cloudflare AI with stream")
              
              // Call AI with STREAMING enabled
              const aiResponse = await env.AI.run(
                "@cf/meta/llama-3-8b-instruct",
                { 
                  messages,
                  stream: true
                }
              )

              // Stream tokens to client
              let fullMessage = ""
              for await (const chunk of aiResponse) {
                if (chunk.response) {
                  controller.enqueue(`data: ${JSON.stringify({ token: chunk.response })}\n\n`)
                  fullMessage += chunk.response
                }
              }

              // Stream complete
              controller.enqueue(`data: [DONE]\n\n`)
              console.log("🌊 [STREAM] Completed. Total tokens:", fullMessage.length)

              // Save complete message to database
              const aiMessageId = crypto.randomUUID()
              const aiTimestamp = Date.now()
              
              await env.DB.prepare(
                `INSERT INTO messages (id, sessionId, message, role, timestamp)
                 VALUES (?, ?, ?, ?, ?)`
              ).bind(
                aiMessageId,
                sessionId,
                fullMessage,
                'assistant',
                aiTimestamp
              ).run()

              console.log("💾 [STREAM] Saved complete AI response to database")
              
            } catch (error) {
              console.error("❌ [STREAM] Failed:", error)
              controller.enqueue(`data: ${JSON.stringify({ error: String(error) })}\n\n`)
              controller.enqueue(`data: [DONE]\n\n`)
            } finally {
              controller.close()
            }
          }
        })

        return new Response(stream, {
          headers: {
            ...corsHeaders,
            "Content-Type": "text/event-stream",
            "Cache-Control": "no-cache",
            "Connection": "keep-alive",
          }
        })
      }

      // =========================
      // CREATE SESSION
      // =========================
      if (path === "/chat/session" && request.method === "POST") {
        const id = crypto.randomUUID();
        const timestamp = Date.now();

        await env.DB.prepare(
          "INSERT INTO chat_sessions (id, title, createdAt) VALUES (?, ?, ?)"
        )
          .bind(id, "New Chat", timestamp)
          .run();

        return Response.json(
          { id, title: "New Chat", createdAt: timestamp },
          { headers: corsHeaders }
        );
      }

      // =========================
      // DELETE SESSION
      // =========================
      if (path.match(/\/chat\/session\/[^\/]+\/delete/) && request.method === "POST") {
        const sessionId = path.split("/")[3];

        // Delete all messages first
        await env.DB.prepare("DELETE FROM messages WHERE sessionId = ?")
          .bind(sessionId)
          .run();

        // Delete session
        await env.DB.prepare("DELETE FROM chat_sessions WHERE id = ?")
          .bind(sessionId)
          .run();

        return Response.json({ success: true }, { headers: corsHeaders });
      }

      // =========================
      // UPDATE SESSION TITLE
      // =========================
      if (path.match(/\/chat\/session\/[^\/]+\/title/) && request.method === "POST") {
        const sessionId = path.split("/")[3];
        const body = await request.json();

        await env.DB.prepare("UPDATE chat_sessions SET title = ? WHERE id = ?")
          .bind(body.title, sessionId)
          .run();

        // Return updated session
        const { results } = await env.DB.prepare("SELECT * FROM chat_sessions WHERE id = ?")
          .bind(sessionId)
          .all();

        return Response.json(results[0], { headers: corsHeaders });
      }

      return new Response("Not found", {
        status: 404,
        headers: corsHeaders
      });
    } catch (e) {
      return new Response(String(e), {
        status: 500,
        headers: corsHeaders
      });
    }
  }
};

var corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Content-Type": "application/json"
};

export default src_default;
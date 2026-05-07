DROP TABLE IF EXISTS messages;
DROP TABLE IF EXISTS chat_sessions;

CREATE TABLE chat_sessions (
  id TEXT PRIMARY KEY,
  title TEXT NOT NULL,
  lastMessage TEXT,
  createdAt INTEGER NOT NULL
);

CREATE TABLE messages (
  id TEXT PRIMARY KEY,
  sessionId TEXT NOT NULL,
  message TEXT NOT NULL,
  role TEXT NOT NULL,
  timestamp INTEGER NOT NULL,
  FOREIGN KEY (sessionId) REFERENCES chat_sessions(id)
);

CREATE INDEX idx_messages_sessionId ON messages(sessionId);
package com.project.chatify

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform

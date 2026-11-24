package com.example.komposearkiv

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
package com.reguchatai.llamaandroid.llm

interface LlamaCallback {
    fun onToken(token: String)
    fun onError(error: Throwable) {}
    fun onComplete() {}
    fun onSpeed(tokensPerSecond: Float) {}
}
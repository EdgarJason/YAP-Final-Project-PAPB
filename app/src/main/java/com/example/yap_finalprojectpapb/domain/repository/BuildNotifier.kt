package com.example.yap_finalprojectpapb.domain.repository

interface BuildNotifier {
    fun ensureChannel()
    fun notifyBuildReady(prompt: String)
    fun notifyBuildFailed(prompt: String, reason: String)
    fun notifyAwaitingAnswer(prompt: String)
}

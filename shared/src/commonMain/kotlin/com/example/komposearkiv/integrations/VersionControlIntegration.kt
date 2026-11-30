package com.example.komposearkiv.integrations

enum class VcsProviderType {
    GIT,
    SVN,
}

data class VcsCommandResult(
    val success: Boolean,
    val stdout: String,
    val stderr: String = "",
)

data class PackageVcsBinding(
    val packageId: Int,
    val provider: VcsProviderType,
    val workingCopyPath: String,
    val remoteUrl: String = "",
)

/**
 * Version control abstraction for Git and SVN (`docs/11-clone-plan.md` Fase 8).
 */
interface VersionControlAdapter {
    fun status(binding: PackageVcsBinding): VcsCommandResult
    fun update(binding: PackageVcsBinding): VcsCommandResult
    fun commit(binding: PackageVcsBinding, message: String): VcsCommandResult
    fun history(binding: PackageVcsBinding, limit: Int = 10): VcsCommandResult
}

expect object NativeProcessVcsAdapter : VersionControlAdapter

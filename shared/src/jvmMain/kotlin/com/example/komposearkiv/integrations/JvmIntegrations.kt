package com.example.komposearkiv.integrations

import java.io.File

actual object NativeProcessVcsAdapter : VersionControlAdapter {
    override fun status(binding: PackageVcsBinding): VcsCommandResult =
        runVcs(binding.workingCopyPath, vcsBinary(binding.provider), "status")

    override fun update(binding: PackageVcsBinding): VcsCommandResult = when (binding.provider) {
        VcsProviderType.GIT -> runVcs(binding.workingCopyPath, "git", "pull")
        VcsProviderType.SVN -> runVcs(binding.workingCopyPath, "svn", "update")
    }

    override fun commit(binding: PackageVcsBinding, message: String): VcsCommandResult = when (binding.provider) {
        VcsProviderType.GIT -> runVcs(binding.workingCopyPath, "git", "commit", "-am", message)
        VcsProviderType.SVN -> runVcs(binding.workingCopyPath, "svn", "commit", "-m", message)
    }

    override fun history(binding: PackageVcsBinding, limit: Int): VcsCommandResult = when (binding.provider) {
        VcsProviderType.GIT -> runVcs(binding.workingCopyPath, "git", "log", "-n", limit.toString(), "--oneline")
        VcsProviderType.SVN -> runVcs(binding.workingCopyPath, "svn", "log", "-l", limit.toString())
    }

    private fun vcsBinary(provider: VcsProviderType): String = when (provider) {
        VcsProviderType.GIT -> "git"
        VcsProviderType.SVN -> "svn"
    }

    private fun runVcs(workingDir: String, vararg cmd: String): VcsCommandResult = try {
        val process = ProcessBuilder(*cmd)
            .directory(File(workingDir))
            .start()
        val stdout = process.inputStream.bufferedReader().readText()
        val stderr = process.errorStream.bufferedReader().readText()
        val exitCode = process.waitFor()
        VcsCommandResult(success = exitCode == 0, stdout = stdout, stderr = stderr)
    } catch (e: Exception) {
        VcsCommandResult(success = false, stdout = "", stderr = e.message ?: "Process failed")
    }
}

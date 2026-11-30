package com.example.komposearkiv.security

import com.example.komposearkiv.core.data.ModelRepository

/**
 * Security, locking, policies, baselines/snapshots, and versioning entities
 * aligned with `docs/ea_schema.txt` (`t_sec*`, `t_snapshot`, `t_version`).
 */

data class EaSecUser(
    val userId: String,
    val userLogin: String,
    val firstName: String = "",
    val surname: String = "",
    val department: String = "",
    val passwordHash: String = "",
)

data class EaSecGroup(
    val groupId: String,
    val groupName: String,
    val description: String = "",
)

data class EaSecPermission(
    val permissionId: Int,
    val permissionName: String,
)

data class EaSecLock(
    val userId: String,
    val groupId: String = "",
    val entityType: String,
    val entityId: String,
    val timestamp: String,
    val lockType: String = "Exclusive",
)

data class EaSecPolicy(
    val property: String,
    val value: String,
)

data class EaSnapshot(
    val snapshotId: String,
    val seriesId: String,
    val position: Int,
    val snapshotName: String,
    val notes: String = "",
    val style: String = "",
    val elementId: String,
    val elementType: String = "Package",
    val strContent: String,
)

data class EaVersion(
    val elementId: String,
    val versionId: String,
    val elementType: String = "Package",
    val flags: String = "",
    val externalFile: String = "",
    val notes: String = "",
    val owner: String = "",
    val versionDate: String = "",
    val branch: String = "main",
    val elementXml: String = "",
)

object SecuritySchemaSql {
    val createTableStatements: List<String> = listOf(
        """
        CREATE TABLE IF NOT EXISTS t_secuser (
            UserID TEXT PRIMARY KEY,
            UserLogin TEXT NOT NULL UNIQUE,
            FirstName TEXT,
            Surname TEXT,
            Department TEXT,
            Password TEXT
        );
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS t_secgroup (
            GroupID TEXT PRIMARY KEY,
            GroupName TEXT NOT NULL,
            Description TEXT
        );
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS t_secpermission (
            PermissionID INTEGER PRIMARY KEY,
            PermissionName TEXT NOT NULL
        );
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS t_secusergroup (
            UserID TEXT NOT NULL,
            GroupID TEXT NOT NULL,
            PRIMARY KEY (UserID, GroupID)
        );
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS t_secgrouppermission (
            GroupID TEXT NOT NULL,
            PermissionID INTEGER NOT NULL,
            PRIMARY KEY (GroupID, PermissionID)
        );
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS t_secuserpermission (
            UserID TEXT NOT NULL,
            PermissionID INTEGER NOT NULL,
            PRIMARY KEY (UserID, PermissionID)
        );
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS t_seclocks (
            UserID TEXT NOT NULL,
            GroupID TEXT,
            EntityType TEXT NOT NULL,
            EntityID TEXT NOT NULL,
            Timestamp TEXT NOT NULL,
            LockType TEXT NOT NULL,
            PRIMARY KEY (EntityType, EntityID)
        );
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS t_secpolicies (
            Property TEXT PRIMARY KEY,
            Value TEXT
        );
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS t_snapshot (
            SnapshotID TEXT PRIMARY KEY,
            SeriesID TEXT NOT NULL,
            Position INTEGER NOT NULL DEFAULT 0,
            SnapshotName TEXT NOT NULL,
            Notes TEXT,
            Style TEXT,
            ElementID TEXT NOT NULL,
            ElementType TEXT NOT NULL,
            StrContent TEXT,
            BinContent1 BLOB,
            BinContent2 BLOB
        );
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS t_version (
            ElementID TEXT NOT NULL,
            VersionID TEXT NOT NULL,
            ElementType TEXT NOT NULL,
            Flags TEXT,
            ExternalFile TEXT,
            Notes TEXT,
            Owner TEXT,
            VersionDate TEXT,
            Branch TEXT,
            ElementXML TEXT,
            PRIMARY KEY (ElementID, VersionID)
        );
        """.trimIndent(),
    )
}

class SecurityAndVersioningManager {
    private val users = linkedMapOf<String, EaSecUser>()
    private val groups = linkedMapOf<String, EaSecGroup>()
    private val permissions = linkedMapOf<Int, EaSecPermission>()
    private val userGroups = mutableSetOf<Pair<String, String>>()
    private val groupPermissions = mutableSetOf<Pair<String, Int>>()
    private val userPermissions = mutableSetOf<Pair<String, Int>>()
    private val locks = linkedMapOf<Pair<String, String>, EaSecLock>()
    private val policies = linkedMapOf<String, EaSecPolicy>()
    private val snapshots = linkedMapOf<String, EaSnapshot>()
    private val versions = linkedMapOf<Pair<String, String>, EaVersion>()
    private var snapshotSeq = 1

    // Users, Groups, Permissions
    fun saveUser(user: EaSecUser): EaSecUser {
        users[user.userId] = user
        return user
    }

    fun getUser(userId: String): EaSecUser? = users[userId]

    fun saveGroup(group: EaSecGroup): EaSecGroup {
        groups[group.groupId] = group
        return group
    }

    fun savePermission(permission: EaSecPermission): EaSecPermission {
        permissions[permission.permissionId] = permission
        return permission
    }

    fun assignUserToGroup(userId: String, groupId: String) {
        userGroups += userId to groupId
    }

    fun grantGroupPermission(groupId: String, permissionId: Int) {
        groupPermissions += groupId to permissionId
    }

    fun grantUserPermission(userId: String, permissionId: Int) {
        userPermissions += userId to permissionId
    }

    fun getEffectivePermissions(userId: String): Set<EaSecPermission> {
        val permIds = mutableSetOf<Int>()
        userPermissions.filter { it.first == userId }.forEach { permIds += it.second }
        val gIds = userGroups.filter { it.first == userId }.map { it.second }.toSet()
        groupPermissions.filter { it.first in gIds }.forEach { permIds += it.second }
        return permIds.mapNotNull { permissions[it] }.toSet()
    }

    fun hasPermission(userId: String, permissionName: String): Boolean =
        getEffectivePermissions(userId).any { it.permissionName.equals(permissionName, ignoreCase = true) }

    // Locks (t_seclocks)
    fun acquireLock(
        userId: String,
        entityType: String,
        entityId: String,
        timestamp: String = "2026-11-25T12:00:00",
        lockType: String = "Exclusive",
        groupId: String = "",
    ): Boolean {
        val key = entityType to entityId
        val existing = locks[key]
        if (existing != null && existing.userId != userId) {
            return false
        }
        locks[key] = EaSecLock(
            userId = userId,
            groupId = groupId,
            entityType = entityType,
            entityId = entityId,
            timestamp = timestamp,
            lockType = lockType,
        )
        return true
    }

    fun releaseLock(userId: String, entityType: String, entityId: String): Boolean {
        val key = entityType to entityId
        val existing = locks[key] ?: return false
        if (existing.userId != userId) return false
        locks.remove(key)
        return true
    }

    fun getLock(entityType: String, entityId: String): EaSecLock? = locks[entityType to entityId]

    fun isLockedByOther(userId: String, entityType: String, entityId: String): Boolean {
        val lock = getLock(entityType, entityId) ?: return false
        return lock.userId != userId
    }

    // Policies (t_secpolicies)
    fun setPolicy(property: String, value: String) {
        policies[property] = EaSecPolicy(property, value)
    }

    fun getPolicy(property: String): String? = policies[property]?.value

    // Baselines & Snapshots (t_snapshot, t_version)
    fun createPackageBaseline(
        repo: ModelRepository,
        packageId: Int,
        snapshotName: String,
        notes: String = "",
        seriesId: String = "BASELINES",
    ): EaSnapshot? {
        val pkg = repo.getPackage(packageId) ?: return null
        val elements = repo.getElementsByPackage(packageId)
        val diagrams = repo.getDiagramsByPackage(packageId)
        val xmlPayload = buildString {
            appendLine("<Baseline packageId=\"${pkg.packageId}\" name=\"${pkg.name}\" guid=\"${pkg.eaGuid}\">")
            for (el in elements) {
                appendLine("  <Element id=\"${el.objectId}\" type=\"${el.objectType}\" name=\"${el.name}\" stereotype=\"${el.stereotype}\" />")
            }
            for (d in diagrams) {
                appendLine("  <Diagram id=\"${d.diagramId}\" type=\"${d.diagramType}\" name=\"${d.name}\" />")
            }
            append("</Baseline>")
        }
        val snapId = "{SNAP-${snapshotSeq++}}"
        val position = snapshots.values.count { it.elementId == pkg.eaGuid } + 1
        val snap = EaSnapshot(
            snapshotId = snapId,
            seriesId = seriesId,
            position = position,
            snapshotName = snapshotName,
            notes = notes,
            elementId = pkg.eaGuid,
            elementType = "Package",
            strContent = xmlPayload,
        )
        snapshots[snapId] = snap
        return snap
    }

    fun getSnapshotsForElement(elementGuid: String): List<EaSnapshot> =
        snapshots.values.filter { it.elementId == elementGuid }.sortedBy { it.position }

    fun saveVersion(version: EaVersion): EaVersion {
        versions[version.elementId to version.versionId] = version
        return version
    }

    fun getVersionsForElement(elementId: String): List<EaVersion> =
        versions.values.filter { it.elementId == elementId }
}

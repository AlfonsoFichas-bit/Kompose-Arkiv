package com.example.komposearkiv

import com.example.komposearkiv.core.data.InMemoryModelRepository
import com.example.komposearkiv.core.data.SampleUmlModelFactory
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaPackage
import com.example.komposearkiv.integrations.BpsimSimulator
import com.example.komposearkiv.integrations.ExecutionProfiler
import com.example.komposearkiv.security.EaSecGroup
import com.example.komposearkiv.security.EaSecPermission
import com.example.komposearkiv.security.EaSecUser
import com.example.komposearkiv.security.EaVersion
import com.example.komposearkiv.security.SecurityAndVersioningManager
import com.example.komposearkiv.security.SecuritySchemaSql
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class Phase7And8Test {

    @Test
    fun securityUsersGroupsLocksPoliciesAndBaselinesWork() {
        val sec = SecurityAndVersioningManager()
        val (repo, _) = SampleUmlModelFactory.createSeededRepository()
        val domainPkg = repo.getAllPackages().first { it.name == "Domain Model" }

        sec.saveUser(EaSecUser(userId = "u1", userLogin = "alice", firstName = "Alice"))
        sec.saveUser(EaSecUser(userId = "u2", userLogin = "bob", firstName = "Bob"))
        sec.saveGroup(EaSecGroup(groupId = "g_arch", groupName = "Architects"))
        sec.savePermission(EaSecPermission(1, "EditDiagrams"))
        sec.savePermission(EaSecPermission(2, "ManageSecurity"))

        sec.assignUserToGroup("u1", "g_arch")
        sec.grantGroupPermission("g_arch", 1)
        sec.grantUserPermission("u1", 2)

        assertTrue(sec.hasPermission("u1", "EditDiagrams"))
        assertTrue(sec.hasPermission("u1", "ManageSecurity"))
        assertFalse(sec.hasPermission("u2", "EditDiagrams"))

        assertTrue(sec.acquireLock("u1", "Package", domainPkg.eaGuid))
        assertTrue(sec.isLockedByOther("u2", "Package", domainPkg.eaGuid))
        assertFalse(sec.acquireLock("u2", "Package", domainPkg.eaGuid))
        assertTrue(sec.releaseLock("u1", "Package", domainPkg.eaGuid))
        assertTrue(sec.acquireLock("u2", "Package", domainPkg.eaGuid))

        sec.setPolicy("RequireLockToEdit", "1")
        assertEquals("1", sec.getPolicy("RequireLockToEdit"))

        val snap = sec.createPackageBaseline(repo, domainPkg.packageId, "v1.0 Baseline")
        assertNotNull(snap)
        assertTrue(snap.strContent.contains("<Baseline"))
        assertTrue(snap.strContent.contains("User"))
        assertEquals(1, sec.getSnapshotsForElement(domainPkg.eaGuid).size)

        sec.saveVersion(EaVersion(elementId = domainPkg.eaGuid, versionId = "1.0", owner = "alice", branch = "main"))
        assertEquals(1, sec.getVersionsForElement(domainPkg.eaGuid).size)

        val secDdl = SecuritySchemaSql.createTableStatements.joinToString("\n")
        assertTrue(secDdl.contains("t_secuser"))
        assertTrue(secDdl.contains("t_seclocks"))
        assertTrue(secDdl.contains("t_snapshot"))
    }

    @Test
    fun bpsimSimulatorAndExecutionProfilerProduceTraces() {
        val repo = InMemoryModelRepository()
        val pkg = repo.savePackage(EaPackage(name = "Process"))
        val start = repo.saveElement(EaElement(packageId = pkg.packageId, objectType = "Action", name = "ReceiveOrder"))
        val validate = repo.saveElement(EaElement(packageId = pkg.packageId, objectType = "Action", name = "ValidatePayment"))
        val ship = repo.saveElement(EaElement(packageId = pkg.packageId, objectType = "Action", name = "ShipOrder"))

        repo.saveConnector(EaConnector(connectorType = "ControlFlow", startObjectId = start.objectId, endObjectId = validate.objectId))
        repo.saveConnector(EaConnector(connectorType = "ControlFlow", startObjectId = validate.objectId, endObjectId = ship.objectId))

        val sim = BpsimSimulator()
        val report = sim.runSimulation(
            repo = repo,
            packageId = pkg.packageId,
            tokenCount = 4,
            taskDurationsByElementId = mapOf(start.objectId to 2.0, validate.objectId to 3.0, ship.objectId to 10.0),
        )
        assertEquals(4, report.tokensSimulated)
        assertEquals(60.0, report.totalElapsedMinutes, 0.01)
        assertEquals(4, report.visitCounts[ship.objectId])
        assertEquals(12, report.trace.size)

        val profiler = ExecutionProfiler()
        profiler.record("AutoLayout", 45)
        profiler.record("AutoLayout", 55)
        profiler.record("ExportPng", 120)
        val hotspots = profiler.getHotspots()
        assertEquals("ExportPng", hotspots.first().operationName)
        assertEquals(100L, hotspots[1].durationMs)
        assertEquals(2, hotspots[1].callCount)
    }
}

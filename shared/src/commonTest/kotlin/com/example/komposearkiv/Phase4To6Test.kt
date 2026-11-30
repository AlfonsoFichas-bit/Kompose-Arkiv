package com.example.komposearkiv

import com.example.komposearkiv.api.BasicEaScriptHost
import com.example.komposearkiv.api.EaApiRepository
import com.example.komposearkiv.api.EaApiSession
import com.example.komposearkiv.codegen.CodeEngineering
import com.example.komposearkiv.codegen.CodeLanguage
import com.example.komposearkiv.core.data.SampleUmlModelFactory
import com.example.komposearkiv.docsgen.DocumentFormat
import com.example.komposearkiv.docsgen.EaDocumentGenerator
import com.example.komposearkiv.mdg.MdgTechnologyLoader
import com.example.komposearkiv.mdg.MdgTechnologyRegistry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class Phase4To6Test {

    @Test
    fun comApiAndScriptHostCreateAndUpdateElements() {
        val (repo, _) = SampleUmlModelFactory.createSeededRepository()
        val domainPkgId = repo.searchElements("User").first().packageId
        val apiRepo = EaApiRepository(repo, selectedPackageId = domainPkgId)
        val session = EaApiSession()

        val host = BasicEaScriptHost(apiRepo, session)
        val script = """
            Repository.EnsureOutputVisible("Script");
            var thePackage = Repository.GetTreeSelectedPackage();
            var e = thePackage.Elements.AddNew("LoginUseCase", "UseCase");
            e.Stereotype = "testcase";
            e.Update();
            Session.Output(e.Name);
        """.trimIndent()

        val result = host.run(script)
        assertTrue(result.success, "Script failed: ${result.error}")
        assertTrue(apiRepo.isOutputVisible("Script"))
        assertEquals(listOf("LoginUseCase"), result.outputs)

        val created = repo.searchElements("LoginUseCase").single()
        assertEquals("UseCase", created.objectType)
        assertEquals("testcase", created.stereotype)

        val xml = apiRepo.sqlQuery("SELECT Name, Object_Type FROM t_object WHERE Name = 'LoginUseCase';")
        assertTrue(xml.contains("<EADATA>"))
        assertTrue(xml.contains("<Name>LoginUseCase</Name>"))
    }

    @Test
    fun documentGeneratorProducesHtmlRtfAndMarkdown() {
        val (repo, _) = SampleUmlModelFactory.createSeededRepository()
        val domainPkgId = repo.searchElements("User").first().packageId

        val gen = EaDocumentGenerator()
        gen.populateFromPackage(repo, domainPkgId)

        val html = gen.save(DocumentFormat.HTML)
        val rtf = gen.save(DocumentFormat.RTF)
        val md = gen.save(DocumentFormat.MARKDOWN)

        assertTrue(html.contains("<h1>Package Report"))
        assertTrue(html.contains("User"))
        assertTrue(rtf.startsWith("{\\rtf1"))
        assertTrue(rtf.contains("User"))
        assertTrue(md.contains("## User"))
    }

    @Test
    fun codeEngineeringRoundTripWorksForKotlinAndJava() {
        val (repo, _) = SampleUmlModelFactory.createSeededRepository()
        val domainPkgId = repo.searchElements("User").first().packageId
        val user = repo.searchElements("User").first()

        val ktSource = CodeEngineering.generateSource(
            element = user,
            attributes = repo.getAttributes(user.objectId),
            operations = repo.getOperations(user.objectId),
            language = CodeLanguage.KOTLIN,
        )
        assertTrue(ktSource.contains("class User"))
        assertTrue(ktSource.contains("private var email: String"))
        assertTrue(ktSource.contains("fun authenticate(password: String): Boolean"))

        val javaSource = CodeEngineering.generateSource(
            element = user,
            attributes = repo.getAttributes(user.objectId),
            operations = repo.getOperations(user.objectId),
            language = CodeLanguage.JAVA,
        )
        assertTrue(javaSource.contains("public class User"))

        val reversed = CodeEngineering.reverseEngineerKotlin(
            source = """
                class CartService {
                    private var currency: String
                    fun checkout(cartId: Int): Boolean {
                    }
                }
            """.trimIndent(),
            packageId = domainPkgId,
            repo = repo,
        )
        val cart = reversed.single()
        assertEquals("CartService", cart.name)
        assertEquals("currency", repo.getAttributes(cart.objectId).single().name)
        val op = repo.getOperations(cart.objectId).single()
        assertEquals("checkout", op.name)
        assertEquals("Boolean", op.returnType)
        assertEquals("cartId", op.params.single().name)
    }

    @Test
    fun mdgTechnologyLoaderParsesXmlAndRegistersStereotypes() {
        val xml = """
            <MDG.Technology version="1.0">
              <Documentation id="SimpleDiagram" name="Simple Diagram" version="1.0" />
              <DiagramProfile>
                <UMLProfile profiletype="uml2">
                  <Content>
                    <Stereotypes>
                      <Stereotype name="Microservice" alias="Service">
                        <AppliesTo>
                          <Apply type="Component">
                            <Property name="protocol" value="gRPC" />
                          </Apply>
                        </AppliesTo>
                      </Stereotype>
                    </Stereotypes>
                  </Content>
                </UMLProfile>
              </DiagramProfile>
              <ModelTemplates>
                <Model name="Starter" location="Templates/Starter.xml" default="yes" />
              </ModelTemplates>
            </MDG.Technology>
        """.trimIndent()

        val tech = MdgTechnologyLoader.parse(xml)
        val registry = MdgTechnologyRegistry()
        registry.register(tech)

        assertEquals("SimpleDiagram", tech.documentation.id)
        val stereo = registry.findStereotype("Microservice")
        assertNotNull(stereo)
        assertEquals(listOf("Component"), stereo.appliesTo)
        assertEquals("gRPC", stereo.properties["protocol"])
        assertEquals("Starter", tech.modelTemplates.single().name)
    }
}

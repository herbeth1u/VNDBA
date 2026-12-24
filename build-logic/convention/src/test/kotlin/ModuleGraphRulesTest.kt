import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModuleGraphRulesTest {
    private fun declared(
        from: String,
        to: String,
    ) = ModuleEdge(from, to, ModuleEdge.Kind.DECLARED)

    @Test
    fun theEdgesOfTheSkeletonAreAllowed() {
        val edges =
            listOf(
                declared(":app", ":feature:vnlist"),
                declared(":app", ":domain:designsystem"),
                declared(":app", ":data:vnlist"),
                declared(":app", ":core:common"),
                declared(":feature:vnlist", ":data:vnlist"),
                declared(":feature:vnlist", ":domain:designsystem"),
                declared(":feature:vnlist", ":core:common"),
                declared(":data:vnlist", ":core:common"),
            )
        assertEquals(emptyList<String>(), ModuleGraphRules.checkEdges(edges))
    }

    @Test
    fun everyAllowedCellOfTheMatrixPasses() {
        val allowed =
            mapOf(
                ":app" to listOf(":feature:a", ":domain:a", ":data:a", ":core:a"),
                ":feature:a" to listOf(":domain:a", ":data:a", ":core:a"),
                ":domain:a" to listOf(":domain:b", ":data:a", ":core:a"),
                ":data:a" to listOf(":data:b", ":support:a", ":core:a"),
                ":support:a" to listOf(":support:b", ":core:a"),
                ":core:a" to listOf(":core:b"),
            )
        val edges = allowed.flatMap { (from, targets) -> targets.map { declared(from, it) } }
        assertEquals(emptyList<String>(), ModuleGraphRules.checkEdges(edges))
    }

    @Test
    fun everyForbiddenCellOfTheMatrixFails() {
        val forbidden =
            mapOf(
                ":app" to listOf(":support:a"),
                ":feature:a" to listOf(":app", ":feature:b", ":support:a"),
                ":domain:a" to listOf(":app", ":feature:a", ":support:a"),
                ":data:a" to listOf(":app", ":feature:a", ":domain:a"),
                ":support:a" to listOf(":app", ":feature:a", ":domain:a", ":data:a"),
                ":core:a" to listOf(":app", ":feature:a", ":domain:a", ":data:a", ":support:a"),
            )
        forbidden.forEach { (from, targets) ->
            targets.forEach { to ->
                val violations = ModuleGraphRules.checkEdges(listOf(declared(from, to)))
                assertEquals("$from -> $to must be forbidden", 1, violations.size)
            }
        }
    }

    @Test
    fun theViolationNamesTheRule() {
        val dataToDomain = ModuleGraphRules.checkEdges(listOf(declared(":data:a", ":domain:b"))).single()
        assertTrue(dataToDomain, "ARCH-DEP-5" in dataToDomain)
        val featureToSupport = ModuleGraphRules.checkEdges(listOf(declared(":feature:a", ":support:b"))).single()
        assertTrue(featureToSupport, "ARCH-DEP-10" in featureToSupport)
    }

    @Test
    fun anExposedEdgeSaysSo() {
        val edge = ModuleEdge(":feature:a", ":support:c", ModuleEdge.Kind.EXPOSED)
        val violation = ModuleGraphRules.checkEdges(listOf(edge)).single()
        assertTrue(violation, "api" in violation)
    }

    @Test
    fun anExposedEdgeToTheVocabularyModuleIsAllowedFromAppFeatureAndDomain() {
        val edges =
            listOf(":app", ":feature:a", ":domain:a").map {
                ModuleEdge(it, ModuleGraphRules.EXPOSED_VOCABULARY_MODULE, ModuleEdge.Kind.EXPOSED)
            }
        assertEquals(emptyList<String>(), ModuleGraphRules.checkEdges(edges))
    }

    @Test
    fun aDeclaredEdgeToTheVocabularyModuleIsStillForbidden() {
        listOf(":app", ":feature:a", ":domain:a").forEach { from ->
            val violation = ModuleGraphRules.checkEdges(listOf(declared(from, ":support:vndbmodel"))).single()
            assertTrue(violation, "ARCH-DEP-10" in violation)
            assertTrue(violation, "$from -> :support:vndbmodel is forbidden" in violation)
        }
    }

    @Test
    fun anExposedEdgeToAnotherSupportModuleIsStillForbidden() {
        listOf(":app", ":feature:a", ":domain:a").forEach { from ->
            val edge = ModuleEdge(from, ":support:vndbclient", ModuleEdge.Kind.EXPOSED)
            val violation = ModuleGraphRules.checkEdges(listOf(edge)).single()
            assertTrue(violation, "ARCH-DEP-10" in violation)
        }
    }

    @Test
    fun aDataModuleMayStillDeclareTheVocabularyModule() {
        val edges =
            listOf(
                declared(":data:a", ":support:vndbmodel"),
                declared(":support:vndbclient", ":support:vndbmodel"),
            )
        assertEquals(emptyList<String>(), ModuleGraphRules.checkEdges(edges))
    }

    @Test
    fun aTestModuleOnAProductionClasspathFails() {
        listOf(":core:testing", ":core:uitesting", ":support:vndbtesting").forEach { testModule ->
            ModuleEdge.Kind.entries.forEach { kind ->
                val violation = ModuleGraphRules.checkEdges(listOf(ModuleEdge(":data:a", testModule, kind))).single()
                assertTrue(violation, "ARCH-DEP-11" in violation)
            }
        }
        val edges =
            listOf(
                declared(":support:vndbtesting", ":core:testing"),
                declared(":support:vndbtesting", ":support:vndbclient"),
            )
        assertEquals(emptyList<String>(), ModuleGraphRules.checkEdges(edges))
    }

    @Test
    fun aCycleBetweenDataModulesFails() {
        val edges = listOf(declared(":data:a", ":data:b"), declared(":data:b", ":data:c"), declared(":data:c", ":data:a"))
        val violation = ModuleGraphRules.checkEdges(edges).single()
        assertTrue(violation, "ARCH-DEP-2" in violation)
        assertTrue(violation, ":data:a -> :data:b -> :data:c -> :data:a" in violation)
    }

    @Test
    fun anAcyclicChainOfDataModulesPasses() {
        val edges = listOf(declared(":data:a", ":data:b"), declared(":data:b", ":data:c"), declared(":data:a", ":data:c"))
        assertEquals(emptyList<String>(), ModuleGraphRules.checkEdges(edges))
    }

    @Test
    fun aModuleOutsideTheSixRootsFails() {
        assertEquals(2, ModuleGraphRules.checkModules(listOf(":app", ":data:a", ":misc:x", ":ui")).size)
        assertEquals(emptyList<String>(), ModuleGraphRules.checkModules(listOf(":app", ":data:a", ":core:common")))
    }

    @Test
    fun anEdgeToItselfIsIgnored() {
        assertEquals(emptyList<String>(), ModuleGraphRules.checkEdges(listOf(declared(":data:a", ":data:a"))))
    }
}

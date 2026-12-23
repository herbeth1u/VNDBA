package org.vndba.app

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * `L3-I19`, ARCH-DATA-10: the schema is exported, `1.json` is the schema of the code, and no other version exists
 * before the release 5.0.0. The working directory of a unit test is the `app` folder.
 */
class AppDatabaseSchemaTest {
    private val schemaFolder = File("schemas/org.vndba.app.AppDatabase")
    private val schemaFile = File(schemaFolder, "1.json")

    private fun database(): JsonObject =
        Json
            .parseToJsonElement(schemaFile.readText())
            .jsonObject
            .getValue("database")
            .jsonObject

    private fun entities(): JsonArray = database().getValue("entities").jsonArray

    @Test
    fun theVersionIsOneUntilTheRelease() {
        assertEquals(1, APP_DATABASE_VERSION)
    }

    @Test
    fun theSchemaFolderHoldsOnlyOneJson() {
        assertTrue("$schemaFile must exist", schemaFile.isFile)
        assertEquals(listOf("1.json"), schemaFolder.listFiles().orEmpty().map { it.name })
    }

    @Test
    fun theExportedSchemaIsVersionOneWithTheSevenTables() {
        assertEquals(APP_DATABASE_VERSION, database().getValue("version").jsonPrimitive.int)
        assertEquals(
            setOf("vn", "ulist", "label", "ulist_label", "list_sync", "vn_details_blob", "vn_details_access"),
            entities()
                .map {
                    it.jsonObject
                        .getValue("tableName")
                        .jsonPrimitive.content
                }.toSet(),
        )
    }

    @Test
    fun theDetailsTablesKeepTheirRowid() {
        val details =
            entities()
                .map { it.jsonObject }
                .filter {
                    it
                        .getValue("tableName")
                        .jsonPrimitive.content
                        .startsWith("vn_details_")
                }

        assertEquals(2, details.size)
        details.forEach {
            val sql = it.getValue("createSql").jsonPrimitive.content
            assertTrue("no WITHOUT ROWID expected in: $sql", !sql.contains("WITHOUT ROWID", ignoreCase = true))
        }
    }

    @Test
    fun theJunctionTableIsWithoutRowId() {
        val sql =
            entities()
                .map { it.jsonObject }
                .single { it.getValue("tableName").jsonPrimitive.content == "ulist_label" }
                .getValue("createSql")
                .jsonPrimitive.content

        assertTrue("expected WITHOUT ROWID in: $sql", sql.contains("WITHOUT ROWID", ignoreCase = true))
    }
}

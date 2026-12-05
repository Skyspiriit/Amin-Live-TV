package com.enigma.aminlivetv

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class P1aCatalogueProposalTest {
    @Test fun reviewedPatchParsesWithoutRemovingIdsOrReorderingExistingSources() {
        val bytes=File("../channels.json").readBytes()
        val before=CatalogueParser.parse(bytes)
        val document=JSONObject(bytes.toString(Charsets.UTF_8))
        val proposal=JSONObject(File("../docs/p1a/catalogue-proposal.patch.json").readText())
        val sha=MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(""){"%02x".format(it)}
        assertEquals(sha,proposal.getString("requiredBaseSha256"))
        assertFalse(proposal.getBoolean("publicationApproved"))
        assertFalse(proposal.getBoolean("applied"))
        val entries=document.getJSONArray("channels")
        val operations=proposal.getJSONArray("operations")
        for(i in 0 until operations.length()){
            val op=operations.getJSONObject(i);val path=op.getString("path");val value=op.get("value")
            if(path=="/revision"){assertEquals("test",op.getString("op"));assertEquals(document.getInt("revision"),value);continue}
            if(path=="/channels/-"){assertEquals("add",op.getString("op"));entries.put(value);continue}
            val parts=path.split('/');assertEquals("channels",parts[1]);val entry=entries.getJSONObject(parts[2].toInt())
            when(op.getString("op")){
                "test"->assertEquals(entry.get(parts[3]),value)
                "replace"->{assertTrue(parts[3] in setOf("status","lastVerified"));entry.put(parts[3],value)}
                "add"->{assertEquals("-",parts[4]);assertTrue(parts[3] in setOf("streams","sourceAttribution"));entry.getJSONArray(parts[3]).put(value)}
                else->error("Unexpected proposed operation")
            }
        }
        val after=CatalogueParser.parse(document)
        assertEquals(before.revision,after.revision) // publication alone may increment it later
        for(channel in before.channels){
            val updated=after.channels.single{it.id==channel.id}
            assertEquals(channel.streams,updated.streams.take(channel.streams.size))
            assertEquals(channel.name,updated.name)
            assertEquals(channel.categories,updated.categories)
        }
        assertEquals(before.iranianSeries,after.iranianSeries)
        assertTrue(after.channels.any{it.id=="trt-world"})
        // The unapplied P1A proposal must preserve the owner's published revision-13 exclusion.
        for(catalogue in listOf(before,after)) {
            val excluded=catalogue.channels.single{it.id=="iran-international"}
            assertTrue(excluded.streams.isEmpty())
            assertEquals("unavailable",excluded.status)
            assertNull(excluded.youtube)
            assertNull(excluded.officialLiveUrl)
            for(state in Availability.entries) {
                assertFalse(HealthRecord(availability=state,lastSource="previously-successful-source").canShow(excluded))
            }
        }
    }
}

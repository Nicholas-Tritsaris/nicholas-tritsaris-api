package com.nicholastritsaris.nebulainspector

import android.app.Activity
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.IsoDep
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.IOException
import java.util.Locale

class MainActivity : Activity(), NfcAdapter.ReaderCallback {
    private var adapter: NfcAdapter? = null
    private lateinit var status: TextView
    private lateinit var output: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
        }
        status = TextView(this).apply {
            text = "Hanshow Nebula NFC Inspector"
            textSize = 21f
            setPadding(0, 0, 0, 16)
        }
        val help = TextView(this).apply {
            textSize = 15f
            text = "READ-ONLY DIAGNOSTIC\nHold the phone near the label. This app selects the standard NFC Forum Type 4 NDEF application, reads the Capability Container (CC), reports the NDEF file ID and access bytes, then reads NLEN. It does not write, erase, lock or authenticate."
            setPadding(0, 0, 0, 18)
        }
        output = TextView(this).apply {
            textSize = 13f
            typeface = android.graphics.Typeface.MONOSPACE
            text = "Waiting for NFC tag…"
            setTextIsSelectable(true)
        }
        root.addView(status)
        root.addView(help)
        root.addView(ScrollView(this).apply { addView(output) },
            LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        adapter = NfcAdapter.getDefaultAdapter(this)
        if (adapter == null) {
            status.text = "NFC unavailable"
            output.text = "This device does not report an NFC adapter."
        } else if (adapter?.isEnabled != true) {
            status.text = "Enable NFC"
            output.text = "Turn on NFC in Android Settings, then return to this app."
        }
    }

    override fun onResume() {
        super.onResume()
        adapter?.enableReaderMode(this, this,
            NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B or
                NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK, null)
    }

    override fun onPause() {
        adapter?.disableReaderMode(this)
        super.onPause()
    }

    override fun onTagDiscovered(tag: Tag) {
        val techs = tag.techList.joinToString("\n") { "  • $it" }
        val iso = IsoDep.get(tag)
        if (iso == null) {
            show("Tag detected, but IsoDep is unavailable.\nTechnologies:\n$techs")
            return
        }
        val r = StringBuilder()
        r.appendLine("TAG")
        r.appendLine("UID: " + tag.id.hex())
        r.appendLine("Technologies:\n$techs")
        r.appendLine()
        r.appendLine("READ-ONLY ISO-DEP / TYPE 4 CHECK")
        r.appendLine("Only standard SELECT and READ BINARY commands are sent.")
        try {
            iso.timeout = 3000
            iso.connect()

            val selectApp = hex("00 A4 04 00 07 D2 76 00 00 85 01 01 00")
            val appRx = iso.transceive(selectApp)
            r.appendLine("\n1) SELECT NDEF APPLICATION")
            r.appendLine("TX: " + selectApp.hex())
            r.appendLine("RX: " + appRx.hex())
            if (!appRx.ok()) {
                r.appendLine("Standard NDEF application selection failed. No further commands sent.")
                show(r.toString()); return
            }

            val selectCc = hex("00 A4 00 0C 02 E1 03")
            val ccSelRx = iso.transceive(selectCc)
            r.appendLine("\n2) SELECT CAPABILITY CONTAINER (E103)")
            r.appendLine("TX: " + selectCc.hex())
            r.appendLine("RX: " + ccSelRx.hex())
            if (!ccSelRx.ok()) {
                r.appendLine("Could not select the standard CC file.")
                show(r.toString()); return
            }

            val readCc = hex("00 B0 00 00 0F")
            val ccRx = iso.transceive(readCc)
            r.appendLine("\n3) READ CAPABILITY CONTAINER")
            r.appendLine("TX: " + readCc.hex())
            r.appendLine("RX: " + ccRx.hex())
            if (!ccRx.ok() || ccRx.size < 17) {
                r.appendLine("CC read did not return 15 data bytes plus status 9000.")
                show(r.toString()); return
            }
            val cc = ccRx.copyOfRange(0, ccRx.size - 2)
            val ccLength = u16(cc, 0)
            val version = cc[2].toInt() and 0xFF
            val mle = u16(cc, 3)
            val mlc = u16(cc, 5)
            r.appendLine("CC length: $ccLength")
            r.appendLine("Mapping version: 0x" + version.toString(16).uppercase(Locale.ROOT))
            r.appendLine("MLe (maximum read): $mle")
            r.appendLine("MLc (maximum write): $mlc")

            val control = findNdefControl(cc)
            if (control == null) {
                r.appendLine("No NDEF File Control TLV (04 06) found in the bytes read.")
                show(r.toString()); return
            }
            val fileId = control.copyOfRange(0, 2)
            val maxSize = u16(control, 2)
            val readAccess = control[4].toInt() and 0xFF
            val writeAccess = control[5].toInt() and 0xFF
            r.appendLine("\n4) NDEF FILE CONTROL TLV")
            r.appendLine("NDEF file ID: " + fileId.hex())
            r.appendLine("Maximum NDEF size: $maxSize bytes")
            r.appendLine("Read access: 0x" + readAccess.hex2() + " (" + access(readAccess) + ")")
            r.appendLine("Write access: 0x" + writeAccess.hex2() + " (" + access(writeAccess) + ")")

            val selectNdef = byteArrayOf(0x00, 0xA4.toByte(), 0x00, 0x0C, 0x02, fileId[0], fileId[1])
            val fileRx = iso.transceive(selectNdef)
            r.appendLine("\n5) SELECT NDEF FILE")
            r.appendLine("TX: " + selectNdef.hex())
            r.appendLine("RX: " + fileRx.hex())
            if (!fileRx.ok()) {
                r.appendLine("Could not select NDEF file.")
                show(r.toString()); return
            }

            val readNlen = hex("00 B0 00 00 02")
            val nlenRx = iso.transceive(readNlen)
            r.appendLine("\n6) READ NDEF LENGTH (NLEN)")
            r.appendLine("TX: " + readNlen.hex())
            r.appendLine("RX: " + nlenRx.hex())
            if (nlenRx.ok() && nlenRx.size >= 4) {
                r.appendLine("NDEF message length: " + u16(nlenRx, 0) + " bytes")
            } else r.appendLine("Could not read NLEN.")

            r.appendLine("\nSTATUS WORDS")
            r.appendLine("9000 success | 6A82 file/application not found | 6982 security status not satisfied | 6985 conditions not satisfied | 6A86 incorrect parameters")
            r.appendLine("\nThis tests the standard Type 4 NDEF path only. It does not identify or guess Hanshow-private commands.")
            show(r.toString())
        } catch (e: IOException) {
            r.appendLine("\nI/O ERROR: " + (e.message ?: e.javaClass.simpleName))
            show(r.toString())
        } catch (e: Exception) {
            r.appendLine("\nERROR: " + (e.message ?: e.javaClass.simpleName))
            show(r.toString())
        } finally {
            try { iso.close() } catch (_: Exception) { }
        }
    }

    private fun findNdefControl(cc: ByteArray): ByteArray? {
        var i = 7
        while (i + 1 < cc.size) {
            val type = cc[i].toInt() and 0xFF
            if (type == 0x00) { i++; continue }
            if (type == 0xFE) return null
            val len = cc[i + 1].toInt() and 0xFF
            val start = i + 2
            val end = start + len
            if (end > cc.size) return null
            if (type == 0x04 && len == 6) return cc.copyOfRange(start, end)
            i = end
        }
        return null
    }

    private fun access(v: Int) = when (v) {
        0x00 -> "free access"
        0xFF -> "prohibited"
        else -> "application-specific/security condition"
    }
    private fun u16(b: ByteArray, i: Int) =
        ((b[i].toInt() and 0xFF) shl 8) or (b[i + 1].toInt() and 0xFF)
    private fun ByteArray.ok() = size >= 2 && this[size - 2] == 0x90.toByte() && this[size - 1] == 0x00.toByte()
    private fun ByteArray.hex() = joinToString(" ") { "%02X".format(it.toInt() and 0xFF) }
    private fun Int.hex2() = "%02X".format(this)
    private fun hex(s: String) = s.split(" ").map { it.toInt(16).toByte() }.toByteArray()
    private fun show(text: String) {
        runOnUiThread {
            status.text = "Scan complete · read-only"
            output.text = text
        }
    }
}

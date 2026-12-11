package com.example.domain

import kotlin.math.abs

data class QrMatrix(val size: Int, val modules: Array<BooleanArray>)

/**
 * Pure-Kotlin ISO/IEC 18004 Byte-mode QR code generator (Versions 1..6, ECC-L).
 * Ported directly from qr_svg.py.
 */
object QrCodeGenerator {

    private data class QrVersion(
        val version: Int,
        val size: Int,
        val dataCw: Int,
        val ecCw: Int,
        val numBlocks: Int,
        val alignCenters: IntArray,
    )

    private val VERSIONS_L = listOf(
        QrVersion(1, 21, 19, 7, 1, intArrayOf()),
        QrVersion(2, 25, 34, 10, 1, intArrayOf(6, 18)),
        QrVersion(3, 29, 55, 15, 1, intArrayOf(6, 22)),
        QrVersion(4, 33, 80, 20, 1, intArrayOf(6, 26)),
        QrVersion(5, 37, 108, 26, 1, intArrayOf(6, 30)),
        QrVersion(6, 41, 136, 18, 2, intArrayOf(6, 34)),
    )

    private val GF_EXP = IntArray(512)
    private val GF_LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            GF_EXP[i] = x
            GF_LOG[x] = i
            x = x shl 1
            if ((x and 0x100) != 0) {
                x = x xor 0x11D
            }
        }
        for (i in 255 until 512) {
            GF_EXP[i] = GF_EXP[i - 255]
        }
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return GF_EXP[GF_LOG[a] + GF_LOG[b]]
    }

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val nextPoly = IntArray(poly.size + 1)
            val root = GF_EXP[i]
            for (j in poly.indices) {
                nextPoly[j] = nextPoly[j] xor poly[j]
                nextPoly[j + 1] = nextPoly[j + 1] xor gfMul(poly[j], root)
            }
            poly = nextPoly
        }
        return poly
    }

    private fun rsEncode(dataBytes: IntArray, ecLen: Int): IntArray {
        val gen = rsGeneratorPoly(ecLen)
        val res = IntArray(dataBytes.size + ecLen)
        dataBytes.copyInto(res)
        for (i in dataBytes.indices) {
            val coef = res[i]
            if (coef != 0) {
                for (j in 1 until gen.size) {
                    res[i + j] = res[i + j] xor gfMul(gen[j], coef)
                }
            }
        }
        return res.copyOfRange(dataBytes.size, res.size)
    }

    fun generate(text: String): QrMatrix {
        val raw = text.toByteArray(Charsets.UTF_8)
        val spec = VERSIONS_L.firstOrNull { raw.size + 2 <= it.dataCw }
            ?: error("Texto demasiado largo para QR compacto (>134 bytes)")

        val bits = ArrayList<Int>(spec.dataCw * 8)
        // Mode 0100 (Byte)
        bits.add(0); bits.add(1); bits.add(0); bits.add(0)
        for (i in 7 downTo 0) bits.add((raw.size shr i) and 1)
        for (b in raw) {
            val ub = b.toInt() and 0xFF
            for (i in 7 downTo 0) bits.add((ub shr i) and 1)
        }

        val maxBits = spec.dataCw * 8
        val termCount = minOf(4, maxBits - bits.size)
        repeat(termCount) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)

        val codewords = ArrayList<Int>(spec.dataCw)
        for (i in bits.indices step 8) {
            var v = 0
            for (j in 0 until 8) {
                v = (v shl 1) or bits[i + j]
            }
            codewords.add(v)
        }
        val padSeq = intArrayOf(0xEC, 0x11)
        var pIdx = 0
        while (codewords.size < spec.dataCw) {
            codewords.add(padSeq[pIdx % 2])
            pIdx++
        }

        val blockLen = spec.dataCw / spec.numBlocks
        val dataBlocks = Array(spec.numBlocks) { b ->
            IntArray(blockLen) { i -> codewords[b * blockLen + i] }
        }
        val ecBlocks = Array(spec.numBlocks) { b -> rsEncode(dataBlocks[b], spec.ecCw) }

        val finalCw = ArrayList<Int>(spec.dataCw + spec.ecCw * spec.numBlocks)
        for (i in 0 until blockLen) {
            for (b in 0 until spec.numBlocks) finalCw.add(dataBlocks[b][i])
        }
        for (i in 0 until spec.ecCw) {
            for (b in 0 until spec.numBlocks) finalCw.add(ecBlocks[b][i])
        }

        val allBits = ArrayList<Int>(finalCw.size * 8 + 7)
        for (cw in finalCw) {
            for (i in 7 downTo 0) allBits.add((cw shr i) and 1)
        }
        if (spec.version >= 2) repeat(7) { allBits.add(0) }

        val size = spec.size
        val grid = Array(size) { BooleanArray(size) }
        val isFunc = Array(size) { BooleanArray(size) }

        fun setFunc(r: Int, c: Int, v: Boolean) {
            if (r in 0 until size && c in 0 until size) {
                grid[r][c] = v
                isFunc[r][c] = true
            }
        }

        fun placeFinder(top: Int, left: Int) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val r = top + dr
                    val c = left + dc
                    if (r in 0 until size && c in 0 until size) {
                        val inOuter = dr in 0..6 && dc in 0..6 && (dr == 0 || dr == 6 || dc == 0 || dc == 6)
                        val inInner = dr in 2..4 && dc in 2..4
                        setFunc(r, c, inOuter || inInner)
                    }
                }
            }
        }

        placeFinder(0, 0)
        placeFinder(0, size - 7)
        placeFinder(size - 7, 0)

        for (ar in spec.alignCenters) {
            for (ac in spec.alignCenters) {
                if ((ar == 6 && ac == 6) || (ar == 6 && ac == size - 7) || (ar == size - 7 && ac == 6)) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        setFunc(ar + dr, ac + dc, maxOf(abs(dr), abs(dc)) != 1)
                    }
                }
            }
        }

        for (i in 8 until size - 8) {
            setFunc(6, i, i % 2 == 0)
            setFunc(i, 6, i % 2 == 0)
        }

        setFunc(size - 8, 8, true)
        for (i in 0 until 9) {
            if (!isFunc[8][i]) setFunc(8, i, false)
            if (!isFunc[i][8]) setFunc(i, 8, false)
        }
        for (i in 0 until 8) {
            if (!isFunc[8][size - 1 - i]) setFunc(8, size - 1 - i, false)
            if (!isFunc[size - 1 - i][8]) setFunc(size - 1 - i, 8, false)
        }

        var bitIdx = 0
        var upward = true
        var col = size - 1
        while (col > 0) {
            if (col == 6) col--
            val rows = if (upward) (size - 1 downTo 0) else (0 until size)
            for (r in rows) {
                for (dc in intArrayOf(0, -1)) {
                    val c = col + dc
                    if (!isFunc[r][c]) {
                        var b = if (bitIdx < allBits.size) allBits[bitIdx] else 0
                        bitIdx++
                        if ((r + c) % 2 == 0) b = b xor 1
                        grid[r][c] = b == 1
                    }
                }
            }
            upward = !upward
            col -= 2
        }

        val fmt = 0x77C4
        val fmtBits = BooleanArray(15) { i -> ((fmt shr i) and 1) == 1 }
        val tlCoords = listOf(
            8 to 0, 8 to 1, 8 to 2, 8 to 3, 8 to 4, 8 to 5, 8 to 7, 8 to 8,
            7 to 8, 5 to 8, 4 to 8, 3 to 8, 2 to 8, 1 to 8, 0 to 8,
        )
        tlCoords.forEachIndexed { i, (r, c) ->
            grid[r][c] = fmtBits[14 - i]
        }
        for (i in 0 until 7) {
            grid[size - 1 - i][8] = fmtBits[14 - i]
        }
        for (i in 7 until 15) {
            grid[8][size - 15 + i] = fmtBits[14 - i]
        }

        return QrMatrix(size, grid)
    }
}

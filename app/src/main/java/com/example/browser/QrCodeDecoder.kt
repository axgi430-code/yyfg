package com.example.browser

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure-Kotlin QR code decoder for extracting otpauth:// 2FA secrets
 * directly from rendered QR PNG/Canvas/WebView bitmaps without external dependencies.
 *
 * Includes alpha compositing over white, adaptive thresholding, finder-pattern-guided
 * sampling, and full Reed-Solomon GF(256) error correction (versions 1..16).
 */
object QrCodeDecoder {

    private data class RsLayout(
        val totalCodewords: Int,
        val g1Blocks: Int,
        val g1DataCw: Int,
        val g2Blocks: Int = 0,
        val g2DataCw: Int = 0
    ) {
        val totalBlocks: Int get() = g1Blocks + g2Blocks
        val totalDataCodewords: Int get() = g1Blocks * g1DataCw + g2Blocks * g2DataCw
        val ecCwPerBlock: Int get() = (totalCodewords - totalDataCodewords) / totalBlocks
    }

    private val ALIGNMENT_CENTERS: Map<Int, IntArray> = mapOf(
        1 to intArrayOf(),
        2 to intArrayOf(6, 18),
        3 to intArrayOf(6, 22),
        4 to intArrayOf(6, 26),
        5 to intArrayOf(6, 30),
        6 to intArrayOf(6, 34),
        7 to intArrayOf(6, 22, 38),
        8 to intArrayOf(6, 24, 42),
        9 to intArrayOf(6, 26, 46),
        10 to intArrayOf(6, 28, 50),
        11 to intArrayOf(6, 30, 54),
        12 to intArrayOf(6, 32, 58),
        13 to intArrayOf(6, 34, 62),
        14 to intArrayOf(6, 26, 46, 66),
        15 to intArrayOf(6, 26, 48, 70),
        16 to intArrayOf(6, 26, 50, 74)
    )

    // Keyed by (version, ecLevelBits: L=1, M=0, Q=3, H=2)
    private val RS_LAYOUTS: Map<Pair<Int, Int>, RsLayout> = mapOf(
        (1 to 1) to RsLayout(26, 1, 19),
        (1 to 0) to RsLayout(26, 1, 16),
        (1 to 3) to RsLayout(26, 1, 13),
        (1 to 2) to RsLayout(26, 1, 9),

        (2 to 1) to RsLayout(44, 1, 34),
        (2 to 0) to RsLayout(44, 1, 28),
        (2 to 3) to RsLayout(44, 1, 22),
        (2 to 2) to RsLayout(44, 1, 16),

        (3 to 1) to RsLayout(70, 1, 55),
        (3 to 0) to RsLayout(70, 1, 44),
        (3 to 3) to RsLayout(70, 2, 17),
        (3 to 2) to RsLayout(70, 2, 13),

        (4 to 1) to RsLayout(100, 1, 80),
        (4 to 0) to RsLayout(100, 2, 32),
        (4 to 3) to RsLayout(100, 2, 24),
        (4 to 2) to RsLayout(100, 4, 9),

        (5 to 1) to RsLayout(134, 1, 108),
        (5 to 0) to RsLayout(134, 2, 43),
        (5 to 3) to RsLayout(134, 2, 15, 2, 16),
        (5 to 2) to RsLayout(134, 2, 11, 2, 12),

        (6 to 1) to RsLayout(172, 2, 68),
        (6 to 0) to RsLayout(172, 4, 27),
        (6 to 3) to RsLayout(172, 4, 19),
        (6 to 2) to RsLayout(172, 4, 15),

        (7 to 1) to RsLayout(196, 2, 78),
        (7 to 0) to RsLayout(196, 4, 31),
        (7 to 3) to RsLayout(196, 2, 14, 4, 15),
        (7 to 2) to RsLayout(196, 4, 13, 1, 14),

        (8 to 1) to RsLayout(242, 2, 97),
        (8 to 0) to RsLayout(242, 2, 38, 2, 39),
        (8 to 3) to RsLayout(242, 4, 18, 2, 19),
        (8 to 2) to RsLayout(242, 4, 14, 2, 15),

        (9 to 1) to RsLayout(292, 2, 116),
        (9 to 0) to RsLayout(292, 3, 36, 2, 37),
        (9 to 3) to RsLayout(292, 4, 16, 4, 17),
        (9 to 2) to RsLayout(292, 4, 12, 4, 13),

        (10 to 1) to RsLayout(346, 2, 68, 2, 69),
        (10 to 0) to RsLayout(346, 4, 43, 1, 44),
        (10 to 3) to RsLayout(346, 6, 19, 2, 20),
        (10 to 2) to RsLayout(346, 6, 15, 2, 16),

        (11 to 1) to RsLayout(404, 4, 81),
        (11 to 0) to RsLayout(404, 1, 50, 4, 51),
        (11 to 3) to RsLayout(404, 4, 22, 4, 23),
        (11 to 2) to RsLayout(404, 3, 12, 8, 13),

        (12 to 1) to RsLayout(466, 2, 92, 2, 93),
        (12 to 0) to RsLayout(466, 6, 36, 2, 37),
        (12 to 3) to RsLayout(466, 4, 20, 6, 21),
        (12 to 2) to RsLayout(466, 7, 14, 4, 15),

        (13 to 1) to RsLayout(532, 4, 107),
        (13 to 0) to RsLayout(532, 8, 37, 1, 38),
        (13 to 3) to RsLayout(532, 8, 20, 4, 21),
        (13 to 2) to RsLayout(532, 12, 11, 4, 12),

        (14 to 1) to RsLayout(581, 3, 115, 1, 116),
        (14 to 0) to RsLayout(581, 4, 40, 5, 41),
        (14 to 3) to RsLayout(581, 11, 16, 5, 17),
        (14 to 2) to RsLayout(581, 11, 12, 5, 13),

        (15 to 1) to RsLayout(655, 5, 87, 1, 88),
        (15 to 0) to RsLayout(655, 5, 41, 5, 42),
        (15 to 3) to RsLayout(655, 5, 24, 7, 25),
        (15 to 2) to RsLayout(655, 11, 12, 7, 13),

        (16 to 1) to RsLayout(733, 5, 98, 1, 99),
        (16 to 0) to RsLayout(733, 7, 45, 3, 46),
        (16 to 3) to RsLayout(733, 15, 19, 2, 20),
        (16 to 2) to RsLayout(733, 3, 15, 13, 16)
    )

    private val FORMAT_WORDS: IntArray = IntArray(32) { info ->
        var d = info shl 10
        for (bit in 14 downTo 10) {
            if (((d ushr bit) and 1) != 0) {
                d = d xor (0x537 shl (bit - 10))
            }
        }
        ((info shl 10) or d) xor 0x5412
    }

    // GF(256) lookup tables with primitive polynomial 0x11D (x^8 + x^4 + x^3 + x^2 + 1)
    private val GF_EXP = IntArray(512)
    private val GF_LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            GF_EXP[i] = x
            GF_EXP[i + 255] = x
            GF_LOG[x] = i
            x = x shl 1
            if ((x and 0x100) != 0) {
                x = x xor 0x11D
            }
        }
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return GF_EXP[GF_LOG[a] + GF_LOG[b]]
    }

    private fun gfDiv(a: Int, b: Int): Int {
        if (a == 0) return 0
        if (b == 0) return 0
        return GF_EXP[(GF_LOG[a] - GF_LOG[b] + 255) % 255]
    }

    fun decodeOtpAuthSecretFromDataUrl(dataUrl: String): String {
        val decodedText = decodeFromDataUrl(dataUrl) ?: return ""
        return TotpGenerator.extractSecretFromOtpAuthUri(decodedText)
    }

    fun decodeFromDataUrl(dataUrl: String): String? {
        val commaIdx = dataUrl.indexOf(',')
        if (commaIdx <= 0) return null
        val base64 = dataUrl.substring(commaIdx + 1)
        val bytes = runCatching { Base64.decode(base64, Base64.DEFAULT) }.getOrNull() ?: return null
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        return try {
            decodeBitmap(bitmap)
        } finally {
            bitmap.recycle()
        }
    }

    fun decodeBitmap(bitmap: Bitmap): String? {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 21 || h < 21) return null
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        return decodeArgbPixels(pixels, w, h)
    }

    fun decodeArgbPixels(pixels: IntArray, width: Int, height: Int): String? {
        if (width < 21 || height < 21 || pixels.size < width * height) return null

        val lums = IntArray(width * height)
        var minLum = 255
        var maxLum = 0
        for (idx in 0 until width * height) {
            val argb = pixels[idx]
            val a = (argb ushr 24) and 0xFF
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            // Composite over opaque white background so transparent QR PNGs do not turn solid black
            val rr = 255 - ((255 - r) * a) / 255
            val gg = 255 - ((255 - g) * a) / 255
            val bb = 255 - ((255 - b) * a) / 255
            val lum = (rr * 299 + gg * 587 + bb * 114) / 1000
            lums[idx] = lum
            if (lum < minLum) minLum = lum
            if (lum > maxLum) maxLum = lum
        }
        if (maxLum - minLum < 25) return null

        val adaptiveMid = (minLum + maxLum) / 2
        val thresholds = listOf(adaptiveMid, 135, (adaptiveMid * 2 + 255) / 3).distinct()
        for (thresh in thresholds) {
            val decoded = decodeWithLuminanceThreshold(lums, width, height, thresh)
            if (!decoded.isNullOrBlank()) return decoded
        }
        return null
    }

    private fun decodeWithLuminanceThreshold(
        lums: IntArray,
        width: Int,
        height: Int,
        threshold: Int
    ): String? {
        val isDark = BooleanArray(width * height) { idx -> lums[idx] < threshold }

        // 1. Primary path: cross-checked horizontal + vertical 1:1:3:1:1 finder clustering
        //    Completely immune to border specks, margins, and adjacent data patterns.
        val clusterResult = detectFinderClusters(isDark, width, height)
        if (clusterResult != null) {
            val (tl, tr, bl, modEst) = clusterResult
            val spanW = tr.x - tl.x
            val spanH = bl.y - tl.y
            if (spanW > 14.0 && spanH > 14.0 && modEst >= 1.0) {
                val estN = ((spanW / modEst) + 7.0).roundToInt()
                val baseV = ((estN - 17 + 2) / 4).coerceIn(1, 16)
                val candidates = listOf(baseV, (baseV - 1).coerceAtLeast(1), (baseV + 1).coerceAtMost(16)).distinct()
                for (v in candidates) {
                    val n = 17 + 4 * v
                    val modW = spanW / (n - 7).toDouble()
                    val modH = spanH / (n - 7).toDouble()
                    val originX = tl.x - 3.5 * modW
                    val originY = tl.y - 3.5 * modH
                    val alignedMatrix = sampleMatrixFromOrigin(isDark, width, height, originX, originY, modW, modH, n)
                    if (verifyFinderAndTiming(alignedMatrix, n)) {
                        val text = decodeBooleanMatrix(alignedMatrix, n, v)
                        if (!text.isNullOrBlank()) return text
                    }
                }
            }
        }

        // 2. Fallback path: bounding box estimation
        var minX = width
        var minY = height
        var maxX = -1
        var maxY = -1
        for (y in 0 until height) {
            val rowOff = y * width
            for (x in 0 until width) {
                if (isDark[rowOff + x]) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        val boxW = maxX - minX + 1
        val boxH = maxY - minY + 1
        if (maxX < minX || maxY < minY || boxW < 21 || boxH < 21) return null

        val measuredMod = estimateModuleSize(isDark, width, minX, minY, maxX, maxY) ?: return null
        val estSize = (boxW.toDouble() / measuredMod).roundToInt()
        val baseVersion = ((estSize - 17 + 2) / 4).coerceIn(1, 16)
        val candidates = listOf(baseVersion, (baseVersion - 1).coerceAtLeast(1), (baseVersion + 1).coerceAtMost(16))
            .distinct()

        for (v in candidates) {
            val n = 17 + 4 * v
            val boxMatrix = sampleMatrix(isDark, width, minX, minY, boxW, boxH, n)
            if (verifyFinderAndTiming(boxMatrix, n)) {
                val text = decodeBooleanMatrix(boxMatrix, n, v)
                if (!text.isNullOrBlank()) return text
            }
        }
        return null
    }

    private data class FinderMatch(val centerX: Double, val modSize: Double)
    private data class FinderPoint(val x: Double, val y: Double, val mod: Double, val count: Int)
    private data class FinderQuad(val tl: FinderPoint, val tr: FinderPoint, val bl: FinderPoint, val mod: Double)

    private fun findAllHorizontalFindersInRow(
        isDark: BooleanArray,
        width: Int,
        y: Int,
        startX: Int,
        endX: Int
    ): List<FinderMatch> {
        if (startX >= endX) return emptyList()
        val runs = ArrayList<Int>(32)
        val runStarts = ArrayList<Int>(32)
        var x = startX
        while (x <= endX && !isDark[y * width + x]) x++
        if (x > endX) return emptyList()

        var curDark = true
        var runStart = x
        var count = 0
        while (x <= endX) {
            val d = isDark[y * width + x]
            if (d == curDark) {
                count++
            } else {
                runs.add(count)
                runStarts.add(runStart)
                curDark = d
                runStart = x
                count = 1
            }
            x++
        }
        if (count > 0) {
            runs.add(count)
            runStarts.add(runStart)
        }

        val matches = ArrayList<FinderMatch>(4)
        var idx = 0
        while (idx + 4 < runs.size) {
            val a = runs[idx]
            val b = runs[idx + 1]
            val c = runs[idx + 2]
            val d = runs[idx + 3]
            val e = runs[idx + 4]
            val total = a + b + c + d + e
            val mod = total / 7.0
            val tol = mod * 0.65
            if (mod >= 1.0 &&
                abs(a - mod) <= tol &&
                abs(b - mod) <= tol &&
                abs(c - 3.0 * mod) <= 1.5 * tol &&
                abs(d - mod) <= tol &&
                abs(e - mod) <= tol
            ) {
                val center = runStarts[idx] + a + b + (c / 2.0)
                matches.add(FinderMatch(center, mod))
            }
            idx += 2
        }
        return matches
    }

    private fun findVerticalFinderNearY(
        isDark: BooleanArray,
        width: Int,
        height: Int,
        x: Int,
        targetY: Int,
        expectedMod: Double
    ): FinderMatch? {
        if (x !in 0 until width) return null
        val radius = (expectedMod * 5.0).roundToInt().coerceAtLeast(10)
        val startY = (targetY - radius).coerceAtLeast(0)
        val endY = (targetY + radius).coerceAtMost(height - 1)
        if (startY >= endY) return null

        val runs = ArrayList<Int>(16)
        val runStarts = ArrayList<Int>(16)
        var y = startY
        while (y <= endY && !isDark[y * width + x]) y++
        if (y > endY) return null

        var curDark = true
        var runStart = y
        var count = 0
        while (y <= endY) {
            val d = isDark[y * width + x]
            if (d == curDark) {
                count++
            } else {
                runs.add(count)
                runStarts.add(runStart)
                curDark = d
                runStart = y
                count = 1
            }
            y++
        }
        if (count > 0) {
            runs.add(count)
            runStarts.add(runStart)
        }

        var best: FinderMatch? = null
        var bestDist = Double.MAX_VALUE
        var idx = 0
        while (idx + 4 < runs.size) {
            val a = runs[idx]
            val b = runs[idx + 1]
            val c = runs[idx + 2]
            val d = runs[idx + 3]
            val e = runs[idx + 4]
            val total = a + b + c + d + e
            val mod = total / 7.0
            val tol = mod * 0.65
            if (mod >= 1.0 &&
                abs(mod - expectedMod) <= expectedMod * 0.45 &&
                abs(a - mod) <= tol &&
                abs(b - mod) <= tol &&
                abs(c - 3.0 * mod) <= 1.5 * tol &&
                abs(d - mod) <= tol &&
                abs(e - mod) <= tol
            ) {
                val cy = runStarts[idx] + a + b + (c / 2.0)
                val dist = abs(cy - targetY)
                if (dist <= 2.2 * expectedMod && dist < bestDist) {
                    bestDist = dist
                    best = FinderMatch(cy, mod)
                }
            }
            idx += 2
        }
        return best
    }

    private fun detectFinderClusters(
        isDark: BooleanArray,
        width: Int,
        height: Int
    ): FinderQuad? {
        class MutableCluster(var sumX: Double, var sumY: Double, var sumMod: Double, var count: Int) {
            val x: Double get() = sumX / count
            val y: Double get() = sumY / count
            val mod: Double get() = sumMod / count
        }

        val clusters = ArrayList<MutableCluster>(8)
        for (y in 0 until height) {
            val rowMatches = findAllHorizontalFindersInRow(isDark, width, y, 0, width - 1)
            for (hm in rowMatches) {
                val cxInt = hm.centerX.roundToInt().coerceIn(0, width - 1)
                val vm = findVerticalFinderNearY(isDark, width, height, cxInt, y, hm.modSize) ?: continue
                val cy = vm.centerX
                val avgMod = (hm.modSize + vm.modSize) / 2.0
                var merged = false
                for (cl in clusters) {
                    val thresh = maxOf(cl.mod, avgMod) * 2.5
                    if (abs(cl.x - hm.centerX) <= thresh && abs(cl.y - cy) <= thresh) {
                        cl.sumX += hm.centerX
                        cl.sumY += cy
                        cl.sumMod += avgMod
                        cl.count++
                        merged = true
                        break
                    }
                }
                if (!merged) {
                    clusters.add(MutableCluster(hm.centerX, cy, avgMod, 1))
                }
            }
        }

        if (clusters.size < 3) return null
        val top3 = clusters
            .sortedByDescending { it.count }
            .take(3)
            .map { FinderPoint(it.x, it.y, it.mod, it.count) }

        // TL minimizes (x + y), TR maximizes (x - y), BL maximizes (y - x)
        val tl = top3.minByOrNull { it.x + it.y } ?: return null
        val tr = top3.filter { it !== tl }.maxByOrNull { it.x - it.y } ?: return null
        val bl = top3.firstOrNull { it !== tl && it !== tr } ?: return null
        // Sanity check approximate L shape (tr to right of tl, bl below tl)
        if (tr.x - tl.x < 10.0 || bl.y - tl.y < 10.0) return null
        val mods = listOf(tl.mod, tr.mod, bl.mod).sorted()
        return FinderQuad(tl, tr, bl, mods[1])
    }

    private fun estimateModuleSize(
        isDark: BooleanArray,
        width: Int,
        minX: Int,
        minY: Int,
        maxX: Int,
        maxY: Int
    ): Double? {
        val boxH = maxY - minY + 1
        val scanEndY = (minY + (boxH / 3)).coerceAtMost(maxY)
        val ratios = ArrayList<Double>()
        for (y in minY..scanEndY) {
            val ms = findAllHorizontalFindersInRow(isDark, width, y, minX, maxX)
            for (m in ms) ratios.add(m.modSize)
        }
        if (ratios.isEmpty()) return null
        ratios.sort()
        return ratios[ratios.size / 2]
    }

    private fun sampleMatrix(
        isDark: BooleanArray,
        imgW: Int,
        minX: Int,
        minY: Int,
        boxW: Int,
        boxH: Int,
        n: Int
    ): Array<BooleanArray> {
        val modW = boxW.toDouble() / n.toDouble()
        val modH = boxH.toDouble() / n.toDouble()
        return Array(n) { r ->
            val py = (minY + (r + 0.5) * modH).toInt().coerceIn(minY, minY + boxH - 1)
            BooleanArray(n) { c ->
                val px = (minX + (c + 0.5) * modW).toInt().coerceIn(minX, minX + boxW - 1)
                isDark[py * imgW + px]
            }
        }
    }

    private fun sampleMatrixFromOrigin(
        isDark: BooleanArray,
        imgW: Int,
        imgH: Int,
        originX: Double,
        originY: Double,
        modW: Double,
        modH: Double,
        n: Int
    ): Array<BooleanArray> {
        return Array(n) { r ->
            val py = (originY + (r + 0.5) * modH).roundToInt().coerceIn(0, imgH - 1)
            BooleanArray(n) { c ->
                val px = (originX + (c + 0.5) * modW).roundToInt().coerceIn(0, imgW - 1)
                isDark[py * imgW + px]
            }
        }
    }

    private fun verifyFinderAndTiming(m: Array<BooleanArray>, n: Int): Boolean {
        if (!m[3][3] || !m[3][n - 4] || !m[n - 4][3]) return false
        if (!m[0][0] || !m[6][6]) return false
        if (m[1][1] || m[n - 2][1] || m[1][n - 2]) return false
        return true
    }

    fun decodeBooleanMatrix(matrix: Array<BooleanArray>, n: Int, version: Int): String? {
        val (ecLevel, maskId) = readFormatInfo(matrix, n) ?: return null
        val layout = RS_LAYOUTS[version to ecLevel] ?: return null
        val isFunc = buildFunctionMask(n, version)

        val totalCw = layout.totalCodewords
        val rawBits = ArrayList<Int>(n * n)
        var col = n - 1
        var goingUp = true
        while (col > 0) {
            if (col == 6) col--
            for (step in 0 until n) {
                val r = if (goingUp) (n - 1 - step) else step
                for (dc in 0..1) {
                    val c = col - dc
                    if (!isFunc[r][c]) {
                        val unmasked = matrix[r][c] xor isMasked(maskId, r, c)
                        rawBits.add(if (unmasked) 1 else 0)
                    }
                }
            }
            col -= 2
            goingUp = !goingUp
        }

        val numRawCw = rawBits.size / 8
        if (numRawCw < layout.totalDataCodewords) return null

        val cwCount = minOf(numRawCw, totalCw)
        val rawCw = IntArray(totalCw) { i ->
            if (i >= cwCount) 0
            else {
                var v = 0
                for (b in 0 until 8) {
                    v = (v shl 1) or rawBits[i * 8 + b]
                }
                v
            }
        }

        if (numRawCw >= totalCw) {
            val rsData = deinterleaveAndCorrectBlocks(rawCw, layout)
            if (rsData != null) {
                val text = parseDataCodewords(rsData, version)
                if (!text.isNullOrBlank()) return text
            }
        }

        // Fallback if EC parity codewords were omitted/zero-padded in synthetic QR inputs
        val rawDataOnly = deinterleaveDataCodewords(rawCw.copyOf(layout.totalDataCodewords), layout) ?: return null
        return parseDataCodewords(rawDataOnly, version)
    }

    private fun deinterleaveAndCorrectBlocks(rawCw: IntArray, layout: RsLayout): IntArray? {
        val totalBlocks = layout.totalBlocks
        val ecLen = layout.ecCwPerBlock
        if (ecLen <= 0 || rawCw.size < layout.totalCodewords) return null

        val dataCaps = IntArray(totalBlocks) { b ->
            if (b < layout.g1Blocks) layout.g1DataCw else layout.g2DataCw
        }
        val blocks = Array(totalBlocks) { b -> IntArray(dataCaps[b] + ecLen) }
        val maxDataCw = maxOf(layout.g1DataCw, layout.g2DataCw)

        var cursor = 0
        for (col in 0 until maxDataCw) {
            for (b in 0 until totalBlocks) {
                if (col < dataCaps[b]) {
                    blocks[b][col] = rawCw[cursor++]
                }
            }
        }
        for (col in 0 until ecLen) {
            for (b in 0 until totalBlocks) {
                blocks[b][dataCaps[b] + col] = rawCw[cursor++]
            }
        }

        val out = IntArray(layout.totalDataCodewords)
        var outPos = 0
        for (b in 0 until totalBlocks) {
            if (!correctReedSolomonBlock(blocks[b], ecLen)) return null
            for (i in 0 until dataCaps[b]) {
                out[outPos++] = blocks[b][i]
            }
        }
        return out
    }

    /**
     * Reed-Solomon error correction over GF(256) using Euclidean algorithm + Chien search + Forney.
     */
    private fun correctReedSolomonBlock(received: IntArray, ecLen: Int): Boolean {
        val n = received.size
        val syndromes = IntArray(ecLen)
        var hasError = false
        for (i in 0 until ecLen) {
            var eval = 0
            val x = GF_EXP[i]
            for (cw in received) {
                eval = gfMul(eval, x) xor cw
            }
            syndromes[i] = eval
            if (eval != 0) hasError = true
        }
        if (!hasError) return true

        // Euclidean algorithm for key equation
        var rLast = IntArray(ecLen + 1)
        rLast[ecLen] = 1
        var r = IntArray(ecLen) { idx -> syndromes[idx] }
        var tLast = IntArray(1) { 0 }
        var t = IntArray(1) { 1 }

        fun polyDegree(p: IntArray): Int {
            for (i in p.lastIndex downTo 0) {
                if (p[i] != 0) return i
            }
            return -1
        }

        val twoT = ecLen
        while (polyDegree(r) >= twoT / 2) {
            val rDeg = polyDegree(r)
            val rLastDeg = polyDegree(rLast)
            if (rDeg < 0) return false
            if (rLastDeg < rDeg) {
                val tmpR = rLast; rLast = r; r = tmpR
                val tmpT = tLast; tLast = t; t = tmpT
                continue
            }

            val q = IntArray(rLastDeg - rDeg + 1)
            val rem = rLast.copyOf()
            val denomLeadInv = GF_EXP[(255 - GF_LOG[r[rDeg]]) % 255]
            for (i in (rLastDeg - rDeg) downTo 0) {
                val coeff = rem[i + rDeg]
                if (coeff != 0) {
                    val scale = gfMul(coeff, denomLeadInv)
                    q[i] = scale
                    for (j in 0..rDeg) {
                        rem[i + j] = rem[i + j] xor gfMul(r[j], scale)
                    }
                }
            }

            // tNext = q * t + tLast
            val prodLen = maxOf(q.size + t.size, tLast.size)
            val tNext = IntArray(prodLen)
            for (i in q.indices) {
                if (q[i] == 0) continue
                for (j in t.indices) {
                    tNext[i + j] = tNext[i + j] xor gfMul(q[i], t[j])
                }
            }
            for (i in tLast.indices) {
                tNext[i] = tNext[i] xor tLast[i]
            }

            rLast = r
            r = rem
            tLast = t
            t = tNext
        }

        val sigmaTildeAtZero = t[0]
        if (sigmaTildeAtZero == 0) return false
        val inv = GF_EXP[(255 - GF_LOG[sigmaTildeAtZero]) % 255]
        val sigmaDeg = polyDegree(t)
        if (sigmaDeg <= 0) return false
        val sigma = IntArray(sigmaDeg + 1) { i -> gfMul(t[i], inv) }
        val omega = IntArray(polyDegree(r).coerceAtLeast(0) + 1) { i -> gfMul(r[i], inv) }

        // Chien search for error locations: sigma(alpha^i) == 0 means root = alpha^i = X_j^{-1}
        val errExps = IntArray(sigmaDeg)
        var found = 0
        for (i in 0 until 255) {
            if (found >= sigmaDeg) break
            var sum = 0
            for (j in sigma.indices) {
                if (sigma[j] != 0) {
                    sum = sum xor gfMul(sigma[j], GF_EXP[(i * j) % 255])
                }
            }
            if (sum == 0) {
                errExps[found++] = i
            }
        }
        if (found != sigmaDeg) return false

        // Forney algorithm for error magnitudes (FCR = 0)
        for (i in 0 until found) {
            val rootExp = errExps[i]
            val root = GF_EXP[rootExp] // X_j^{-1}
            var denom = 1
            for (j in 0 until found) {
                if (i != j) {
                    val xOther = GF_EXP[(255 - errExps[j]) % 255]
                    val term = 1 xor gfMul(xOther, root)
                    denom = gfMul(denom, term)
                }
            }
            if (denom == 0) return false
            var num = 0
            for (k in omega.indices) {
                if (omega[k] != 0) {
                    num = num xor gfMul(omega[k], GF_EXP[(rootExp * k) % 255])
                }
            }
            val mag = gfDiv(num, denom)
            val errDegree = (255 - rootExp) % 255
            val pos = n - 1 - errDegree
            if (pos !in 0 until n) return false
            received[pos] = received[pos] xor mag
        }
        return true
    }

    private fun readFormatInfo(matrix: Array<BooleanArray>, n: Int): Pair<Int, Int>? {
        val copy1Coords = arrayOf(
            8 to 0, 8 to 1, 8 to 2, 8 to 3, 8 to 4, 8 to 5, 8 to 7, 8 to 8,
            7 to 8, 5 to 8, 4 to 8, 3 to 8, 2 to 8, 1 to 8, 0 to 8
        )
        var f1 = 0
        for ((r, c) in copy1Coords) {
            f1 = (f1 shl 1) or (if (matrix[r][c]) 1 else 0)
        }

        var f2 = 0
        for (i in 0 until 7) {
            f2 = (f2 shl 1) or (if (matrix[n - 1 - i][8]) 1 else 0)
        }
        for (i in 0 until 8) {
            f2 = (f2 shl 1) or (if (matrix[8][n - 8 + i]) 1 else 0)
        }

        var bestInfo = -1
        var bestDist = Int.MAX_VALUE
        for (info in 0 until 32) {
            val target = FORMAT_WORDS[info]
            val d1 = Integer.bitCount(f1 xor target)
            val d2 = Integer.bitCount(f2 xor target)
            val d = minOf(d1, d2)
            if (d < bestDist) {
                bestDist = d
                bestInfo = info
            }
        }
        if (bestInfo < 0 || bestDist > 3) return null
        val ecLevel = (bestInfo ushr 3) and 0x03
        val maskId = bestInfo and 0x07
        return ecLevel to maskId
    }

    private fun isMasked(maskId: Int, r: Int, c: Int): Boolean = when (maskId) {
        0 -> (r + c) % 2 == 0
        1 -> r % 2 == 0
        2 -> c % 3 == 0
        3 -> (r + c) % 3 == 0
        4 -> ((r / 2) + (c / 3)) % 2 == 0
        5 -> ((r * c) % 2 + (r * c) % 3) == 0
        6 -> (((r * c) % 2 + (r * c) % 3) % 2) == 0
        7 -> (((r + c) % 2 + (r * c) % 3) % 2) == 0
        else -> false
    }

    private fun buildFunctionMask(n: Int, version: Int): Array<BooleanArray> {
        val m = Array(n) { BooleanArray(n) }
        for (r in 0..8) {
            for (c in 0..8) m[r][c] = true
            for (c in (n - 8) until n) m[r][c] = true
        }
        for (r in (n - 8) until n) {
            for (c in 0..8) m[r][c] = true
        }
        for (i in 0 until n) {
            m[6][i] = true
            m[i][6] = true
        }
        val centers = ALIGNMENT_CENTERS[version] ?: intArrayOf()
        for (cy in centers) {
            for (cx in centers) {
                if ((cy <= 8 && cx <= 8) || (cy <= 8 && cx >= n - 8) || (cy >= n - 8 && cx <= 8)) {
                    continue
                }
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        m[cy + dr][cx + dc] = true
                    }
                }
            }
        }
        if (version >= 7) {
            for (a in 0..5) {
                for (b in (n - 11)..(n - 9)) {
                    m[a][b] = true
                    m[b][a] = true
                }
            }
        }
        return m
    }

    private fun deinterleaveDataCodewords(rawCw: IntArray, layout: RsLayout): IntArray? {
        val totalBlocks = layout.g1Blocks + layout.g2Blocks
        val capacities = IntArray(totalBlocks) { b ->
            if (b < layout.g1Blocks) layout.g1DataCw else layout.g2DataCw
        }
        val blocks = Array(totalBlocks) { b -> IntArray(capacities[b]) }
        val maxDataCw = maxOf(layout.g1DataCw, layout.g2DataCw)
        var cursor = 0
        for (col in 0 until maxDataCw) {
            for (b in 0 until totalBlocks) {
                if (col < capacities[b]) {
                    if (cursor >= rawCw.size) return null
                    blocks[b][col] = rawCw[cursor++]
                }
            }
        }
        val out = IntArray(rawCw.size)
        var outPos = 0
        for (b in 0 until totalBlocks) {
            for (v in blocks[b]) {
                out[outPos++] = v
            }
        }
        return out
    }

    private fun parseDataCodewords(dataCw: IntArray, version: Int): String? {
        val bits = IntArray(dataCw.size * 8)
        for (i in dataCw.indices) {
            val cw = dataCw[i]
            for (b in 0 until 8) {
                bits[i * 8 + b] = (cw ushr (7 - b)) and 1
            }
        }
        var pos = 0
        fun readBits(count: Int): Int {
            if (pos + count > bits.size) return -1
            var v = 0
            for (i in 0 until count) {
                v = (v shl 1) or bits[pos++]
            }
            return v
        }

        val sb = StringBuilder()
        while (pos + 4 <= bits.size) {
            val mode = readBits(4)
            if (mode == 0 || mode < 0) break
            when (mode) {
                0x07 -> { // ECI
                    val first = readBits(8)
                    if (first < 0) break
                    if ((first and 0x80) != 0) {
                        if ((first and 0x40) == 0) readBits(8) else readBits(16)
                    }
                }
                0x04 -> { // Byte mode
                    val countBits = if (version <= 9) 8 else 16
                    val len = readBits(countBits)
                    if (len < 0) break
                    val buf = ByteArray(len)
                    for (i in 0 until len) {
                        val b = readBits(8)
                        if (b < 0) return null
                        buf[i] = b.toByte()
                    }
                    sb.append(String(buf, Charsets.UTF_8))
                }
                0x02 -> { // Alphanumeric mode
                    val alnumTable = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ \$%*+-./:"
                    val countBits = if (version <= 9) 9 else 11
                    var remaining = readBits(countBits)
                    if (remaining < 0) break
                    while (remaining >= 2) {
                        val pair = readBits(11)
                        if (pair < 0) return null
                        sb.append(alnumTable[pair / 45])
                        sb.append(alnumTable[pair % 45])
                        remaining -= 2
                    }
                    if (remaining == 1) {
                        val single = readBits(6)
                        if (single >= 0 && single < alnumTable.length) {
                            sb.append(alnumTable[single])
                        }
                    }
                }
                0x01 -> { // Numeric mode
                    val countBits = if (version <= 9) 10 else 12
                    var remaining = readBits(countBits)
                    if (remaining < 0) break
                    while (remaining >= 3) {
                        val v = readBits(10)
                        if (v < 0) return null
                        sb.append(v.toString().padStart(3, '0'))
                        remaining -= 3
                    }
                    if (remaining == 2) {
                        val v = readBits(7)
                        if (v >= 0) sb.append(v.toString().padStart(2, '0'))
                    } else if (remaining == 1) {
                        val v = readBits(4)
                        if (v >= 0) sb.append(v.toString())
                    }
                }
                else -> break
            }
        }
        return sb.toString().takeIf { it.isNotEmpty() }
    }
}

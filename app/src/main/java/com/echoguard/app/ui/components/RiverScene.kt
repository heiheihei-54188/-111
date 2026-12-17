package com.echoguard.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.IntSize
import com.echoguard.app.ui.theme.EchoTheme
import kotlin.math.roundToInt
import kotlin.random.Random

// Paint the miniature once per theme. Nearest-neighbour scaling preserves the stepped eaves.
@Composable
internal fun RiverScene(modifier: Modifier) {
    val night = EchoTheme.colors.isDark
    val image = remember(night) { RiverPainting(night).paint() }
    Canvas(modifier) {
        drawImage(image, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
            filterQuality = FilterQuality.None)
    }
}

internal class RiverPainting(private val night: Boolean) {
    private lateinit var canvas: Canvas
    private val brush = Paint().apply { isAntiAlias = false }
    private val random = Random(712)
    private fun ink(day: Int, moon: Int) = Color((if (night) moon else day) or 0xFF000000.toInt())
    private val shadow = ink(0x193C40, 0x0D192D)
    private val tiles = ink(0x286062, 0x1E344D)
    private val roofLight = ink(0x6EA794, 0x48768A)
    private val red = ink(0xA53422, 0x952F26)
    private val orange = ink(0xEB7044, 0xF57337)
    private val gold = ink(0xFFC36D, 0xFFBF55)
    private val light = ink(0xFFF2BA, 0xFFED9A)
    private val fog = ink(0xFFF8DC, 0x607E99)
    private val pine = ink(0x286652, 0x1D4152)
    private val leaves = ink(0x5B9264, 0x29616A)

    private fun box(x: Int, y: Int, w: Int, h: Int, color: Color) {
        brush.color = color
        canvas.drawRect(Rect(x.toFloat(), y.toFloat(), (x+w).toFloat(), (y+h).toFloat()), brush)
    }

    private fun disk(cx: Int, cy: Int, radius: Int, color: Color) {
        for (y in -radius..radius) {
            val w = kotlin.math.sqrt((radius*radius - y*y).toFloat()).roundToInt()
            box(cx-w, cy+y, w*2+1, 1, color)
        }
    }

    private fun sky() {
        box(0, 0, 200, 76, ink(0xFFEBC4, 0x1E304C))
        box(0, 27, 200, 32, ink(0xFFE3B9, 0x283E61))
        box(0, 34, 200, 25, ink(0xFFDBAF, 0x365777))
        box(0, 43, 200, 15, ink(0xFFCE9D, 0x496A88))
        if (night) {
            repeat(52) {
                val x = random.nextInt(86, 200)
                val y = random.nextInt(2, 34)
                box(x, y, 1, 1, if (it%4 == 0) light else fog)
            }
            for ((x,y) in listOf(95 to 10, 139 to 16, 178 to 5)) {
                box(x-1,y,3,1, fog)
                box(x,y-1,1,3, light)
            }
        }
    }

    private fun sun() {
        disk(117, 19, 13, ink(0xFFDBA7, 0x374E69))
        disk(117, 19, 11, ink(0xEF6341, 0xFFEBAF))
        if (night) {
            box(120,12,3,2, gold)
            box(122,15,2,2, gold)
            box(112,24,3,1, gold)
        }
    }

    private fun clouds() {
        for ((x,y) in listOf(98 to 24, 135 to 9, 182 to 19, 72 to 32, 28 to 37, 125 to 31)) {
            box(x-11, y, 26, 1, fog)
            box(x-4, y-1, 13, 1, fog)
            box(x, y-2, 6, 1, fog)
            box(x+15, y+2, 7, 1, fog)
        }
    }

    // Hand-placed ridge lines leave the upper left free for the listening status.
    private fun ridge(points: List<Pair<Int, Int>>, base: Int, rock: Color, lit: Color, mist: Color) {
        for ((a,b) in points.zipWithNext()) {
            for (x in a.first until b.first) {
                val y = a.second + ((x-a.first)*(b.second-a.second).toFloat()/(b.first-a.first)).roundToInt() +
                    random.nextInt(-1, 2)
                val edge = if (a.second > b.second) random.nextInt(2,7) else random.nextInt(0,2)
                box(x,y,1,base-y+1,rock)
                if (edge > 0) box(x,y,1,minOf(edge,base-y+1),lit)
                if (base-y > 6) box(x,base-random.nextInt(1,5),1,3,mist)
            }
        }
    }

    private fun mountains() {
        ridge(listOf(0 to 37, 9 to 32, 20 to 40, 40 to 45, 53 to 39, 65 to 42, 81 to 34,
            86 to 35, 93 to 26, 101 to 38, 105 to 36, 115 to 43, 128 to 27, 132 to 25,
            139 to 34, 144 to 28, 158 to 38, 175 to 26, 182 to 16, 190 to 28, 200 to 14),
            53, ink(0xA1BDA7,0x466986), ink(0xC7D1AB,0x587F96), ink(0xDAD7B3,0x547F96))
        ridge(listOf(0 to 44, 15 to 36, 25 to 41, 28 to 39, 46 to 48, 51 to 46,
            63 to 50, 75 to 40, 81 to 39, 88 to 43, 95 to 42, 102 to 48, 110 to 51,
            122 to 46, 129 to 37, 133 to 37, 142 to 26, 153 to 42, 168 to 41,
            184 to 29, 190 to 34, 200 to 25),54,ink(0x56928A,0x2B526F),
            ink(0x80AE90,0x3C6881),ink(0x80B5A1,0x416782))
        repeat(22) {
            box(random.nextInt(0,186),random.nextInt(46,54),random.nextInt(4,21),1,
                ink(0xD6D9AF,0x537994))
        }
    }

    private fun birds() {
        for ((x,y) in listOf(88 to 23, 96 to 19, 101 to 28, 84 to 27)) {
            box(x-3,y-1,2,1,shadow)
            box(x-1,y,2,1,shadow)
            box(x+1,y-1,2,1,shadow)
            box(x+3,y-2,1,1,shadow)
        }
    }

    private fun river() {
        box(0,54,200,22,ink(0x78B9AA,0x275471))
        box(0,54,200,5,ink(0xA3CEB6,0x3C7186))
        box(0,68,200,8,ink(0x529F99,0x1C405E))
        repeat(115) {
            box(random.nextInt(0,200),random.nextInt(54,76),random.nextInt(1,12),1,
                if (it%3 == 0) ink(0xD2E0B6,0x598498) else ink(0x599E96,0x254D69))
        }
        for (y in 54..75) {
            val w = random.nextInt(2, 13) + (75-y)/3
            box(117-w/2+random.nextInt(-5,5),y,w,1, if (y%3==0) gold else light)
            if (y%2==0) box(98+random.nextInt(0,30),y,3,1,gold)
        }
    }

    private fun tree(x: Int, y: Int, h: Int) {
        box(x,y-h,1,h,shadow)
        for (j in 0 until h-1 step 2) {
            val r = 1+j/3
            box(x-r,y-h+j,2*r+1,2,shadow)
            box(x-r,y-h+j, r+1,1,pine)
            box(x-r+1,y-h+j,1,1,leaves)
        }
    }

    private fun pagoda(x: Int) {
        box(x-1,4,2,10,shadow)
        box(x,3,1,2,gold)
        box(x-2,8,4,1,red)
        repeat(3) { level ->
            val y = 10+level*11
            val span = 6+level*2
            box(x-span,y+6,span*2,7,red)
            box(x-span,y+7,span*2,1,orange)
            for (i in -span+1 until span-1 step 4) {
                box(x+i,y+8,3,4,shadow)
                box(x+i,y+8,2,3,gold)
                box(x+i,y+8,1,2,light)
            }
            for (j in 0..5) {
                val w = level*2 + listOf(2,3,5,7,10,13)[j]
                box(x-w,y+j,w*2,1,if(j==0 || j==5) shadow else tiles)
                box(x-w,y+j, w,1, if (j==5) shadow else roofLight)
                if (j>1) box(x-1,y+j,2,1,tiles)
            }
            box(x-span-4,y+6,span*2+8,1,shadow)
            for (side in listOf(-1,1)) {
                val end = x + side*(span+7)
                box(end-1,y+3,2,3,shadow)
                box(end-1-side*2,y+4,2,1,tiles)
                box(end-1,y+2,2,1,gold)
                box(end-side*3,y+7,1,2,red)
                box(end-side*3-1,y+8,2,2,orange)
                box(end-side*3,y+10,1,1,red)
            }
        }
        box(x-13,44,26,2,shadow)
        box(x-11,46,22,1,roofLight)
        box(x-2,40,4,4,shadow)
    }

    private fun banks() {
        for (x in 119..199) {
            val y = (57 - minOf(13,(x-119)/2) + random.nextInt(0,3) - maxOf(0,x-175)/2)
            val bottom = 57 + (x-119)/10 + random.nextInt(0,2)
            box(x,y,1,bottom-y,shadow)
            box(x,y,1,random.nextInt(2,9),tiles)
            box(x,y,1,2,leaves)
            if (x%5==0) box(x,bottom,random.nextInt(3,10),1,tiles)
        }
        for (x in 132..199 step 4) tree(x,maxOf(34, 49-(x-170).coerceAtLeast(0)/2),random.nextInt(6,17))
        pagoda(158)
        for (x in 127..146 step 4) tree(x,56-(x-127)/4,random.nextInt(5,13))
        for (x in 170..198 step 4) tree(x,54-(x-170)/3,random.nextInt(10,20))
        for (x in 0..65) {
            val y = 41+x/4+random.nextInt(-1,2)
            box(x,y,1,65-y-x/8,tiles)
            box(x,y,1,4,pine)
            if(x%4==0) tree(x,y+2,random.nextInt(4,11))
        }
        for (x in 0..49) {
            val y = 56+x/3+random.nextInt(0,3)
            box(x,y,1,76-y,shadow)
            box(x,y,1,random.nextInt(1,5),pine)
            if(x%5==0) tree(x,y+2,random.nextInt(6,15))
        }
        for (x in 154..199) {
            val y = 79-(x-154)/3+random.nextInt(0,3)
            box(x,y,1,18,shadow)
            if (x%6==0) tree(x,y+1,random.nextInt(5,11))
        }
    }

    private fun boat() {
        box(65,69,31,1,tiles)
        box(68,70,20,1,roofLight)
        box(67,65,27,2,shadow)
        box(69,67,22,1,shadow)
        box(71,68,17,1,shadow)
        box(66,64,3,1,shadow)
        box(92,64,3,1,shadow)
        box(72,61,13,4,red)
        box(73,60,11,1,shadow)
        box(75,59,7,1,shadow)
        box(75,60,6,1,tiles)
        box(71,61,14,1,shadow)
        for (x in 73..83 step 4) box(x,62,2,3,gold)
        box(88,58,1,7,shadow)
        box(87,59,3,2,orange)
        box(88,59,1,2,light)
        box(86,58,5,1,shadow)
        box(69,62,1,4,shadow)
        box(68,61,3,1,shadow)
        box(69,60,1,1,gold)
        for (i in 0..7) box(69-i,63+i,2,1,shadow)
        box(87,71,5,1,gold)
    }

    private fun layer(draw: () -> Unit): ImageBitmap {
        val image = ImageBitmap(200, 76)
        canvas = Canvas(image)
        draw()
        image.prepareToDraw()
        return image
    }

    fun paint() = layer {
        sky()
        sun()
        clouds()
        mountains()
        birds()
        river()
        banks()
        boat()
    }

    // Keep the random stream in the same order as the static home painting.
    fun openingLayers() = RiverLayers(
        layer(::sky), layer(::sun), layer(::clouds), layer(::mountains),
        layer(::river), layer(::banks), layer(::boat)
    )
}

internal class RiverLayers(
    val sky: ImageBitmap, val sun: ImageBitmap, val clouds: ImageBitmap,
    val peaks: ImageBitmap, val river: ImageBitmap, val banks: ImageBitmap, val boat: ImageBitmap
)

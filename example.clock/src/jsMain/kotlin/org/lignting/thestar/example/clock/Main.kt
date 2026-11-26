package org.lignting.thestar.example.clock

import kotlinx.browser.document
import kotlinx.browser.window
import org.lignting.thestar.reactive.Signal
import org.lignting.thestar.reactive.computed
import org.lignting.thestar.reactive.effect
import org.w3c.dom.HTMLElement
import kotlin.js.Date

/** 一次时钟采样。 */
private data class ClockTime(
    val hours: Int,
    val minutes: Int,
    val seconds: Int,
    val millis: Int,
    val dateLabel: String,
)

private val weekdays = listOf("星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六")

private fun readClockTime(): ClockTime {
    val date = Date(Date.now())
    return ClockTime(
        hours = date.getHours(),
        minutes = date.getMinutes(),
        seconds = date.getSeconds(),
        millis = date.getMilliseconds(),
        dateLabel = "${date.getFullYear()} 年 ${date.getMonth() + 1} 月 ${date.getDate()} 日 · ${weekdays[date.getDay()]}",
    )
}

/** 响应式时间源：每 100ms 采样一次。 */
private val time = Signal(readClockTime())

private val hourAngle = computed {
    val t = time.value
    (t.hours % 12 + t.minutes / 60.0 + t.seconds / 3600.0) * 30.0
}

private val minuteAngle = computed {
    val t = time.value
    (t.minutes + t.seconds / 60.0) * 6.0
}

private val secondAngle = computed {
    val t = time.value
    (t.seconds + t.millis / 1000.0) * 6.0
}

private val digitalText = computed {
    val t = time.value
    "${t.hours.pad2()}:${t.minutes.pad2()}:${t.seconds.pad2()}"
}

private val dateText = computed { time.value.dateLabel }

fun main() {
    val root = document.getElementById("app") as? HTMLElement ?: return
    root.innerHTML = clockMarkup()
    bindClock()
    window.setInterval({ time.value = readClockTime() }, 100)
}

private fun bindClock() {
    val hourHand = element("hour-hand")
    val minuteHand = element("minute-hand")
    val secondHand = element("second-hand")
    val digital = element("digital")
    val date = element("date")

    effect { rotate(hourHand, hourAngle.value) }
    effect { rotate(minuteHand, minuteAngle.value) }
    effect { rotate(secondHand, secondAngle.value) }
    effect { digital.textContent = digitalText.value }
    effect { date.textContent = dateText.value }
}

private fun element(id: String): HTMLElement = document.getElementById(id) as HTMLElement

private fun rotate(element: HTMLElement, degrees: Double) {
    element.style.setProperty("transform", "rotate(${degrees}deg)")
}

private fun Int.pad2(): String = toString().padStart(2, '0')

private fun clockMarkup(): String = buildString {
    append("""<div class="clock-card">""")
    append("""<div class="clock-face">""")

    // 60 根刻度，每 5 根加粗一次
    for (i in 0 until 60) {
        val major = if (i % 5 == 0) " major" else ""
        append("""<div class="tick$major" style="transform: rotate(${i * 6}deg)"></div>""")
    }

    // 12 个数字，外层旋转定位，内层反向旋转保证文字水平
    val labels = listOf(12, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11)
    labels.forEachIndexed { index, label ->
        val angle = index * 30
        append("""<div class="numeral" style="transform: rotate(${angle}deg)"><span style="transform: rotate(${-angle}deg)">$label</span></div>""")
    }

    append("""<div class="hand hour-hand" id="hour-hand"></div>""")
    append("""<div class="hand minute-hand" id="minute-hand"></div>""")
    append("""<div class="hand second-hand" id="second-hand"></div>""")
    append("""<div class="pin"></div>""")
    append("""</div>""")

    append("""<div class="readout">""")
    append("""<div class="digital" id="digital">--:--:--</div>""")
    append("""<div class="date" id="date"></div>""")
    append("""</div>""")

    append("""<div class="badges">""")
    append("""<span class="badge">SIGNAL</span>""")
    append("""<span class="badge">COMPUTED</span>""")
    append("""<span class="badge">EFFECT</span>""")
    append("""</div>""")

    append("""<div class="brand">the<span>·</span>star</div>""")
    append("""</div>""")
}

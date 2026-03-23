package z

import java.text.SimpleDateFormat
import java.util.Date

fun Int.formatSeconds(): String {
    val minutes = this / 60
    val seconds = this % 60
    return "%02d:%02d".format(minutes, seconds)
}

fun Long.formatSeconds(): String {
    val minutes = this / 60
    val seconds = this % 60
    return "%02d:%02d".format(minutes, seconds)
}
fun Long.formatTime(fstr:String = "yyyy-MM-dd HH:mm"): String {
    val s = SimpleDateFormat(fstr)
    return s.format(Date(this))
}
fun Long.formatTimeHHmm(fstr:String = "HH:mm"): String {
    val s = SimpleDateFormat(fstr)
    return s.format(Date(this))
}
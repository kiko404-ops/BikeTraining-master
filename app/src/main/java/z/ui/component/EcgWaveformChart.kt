package z.ui.component
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke

@Composable
fun EcgWaveformChart(
    ecgSignalData: FloatArray,
    visibleDataPoints: Int
) {
    val maxDataPoints = ecgSignalData.size
    val waveformColor = Color.Green
    val pendingWaveformAlpha = 0.9f
    val lineThickness = 4f
//    val amplitudeScaleFactor = 1f

    Canvas(modifier = Modifier.fillMaxSize().background(Color(0xff2e2f30))) {
        val centerY = size.height / 2
        val visibleWidth = size.width
        val amplitudeScaleFactor = visibleWidth /10
        // 绘制可见的ECG波形
        val visiblePath = Path()

        // 检查是否有足够的数据点
        if (maxDataPoints > 0 && visibleDataPoints > 0) {
            // 计算第一个可见点的位置
            val startX = 0f
            val startY = centerY - (ecgSignalData[0] * amplitudeScaleFactor)
            visiblePath.moveTo(startX, startY)

            // 连接可见的数据点
            for (i in 1 until visibleDataPoints.coerceAtMost(maxDataPoints)) {
                val x = i.toFloat() / maxDataPoints * visibleWidth
                val y = centerY - (ecgSignalData[i] * amplitudeScaleFactor)
                visiblePath.lineTo(x, y)
            }

            // 绘制可见波形
            drawPath(
                path = visiblePath,
                color = waveformColor,
                style = Stroke(width = lineThickness)
            )

            // 绘制预测的未来波形（可选）
            val predictionOffset = 20
            val predictionStartIndex = visibleDataPoints + predictionOffset

            if (predictionStartIndex < maxDataPoints) {
                visiblePath.reset()
                val predictionPath = visiblePath

                // 开始预测路径
                val firstPredictionX = predictionStartIndex.toFloat() / maxDataPoints * visibleWidth
                val firstPredictionY = centerY - (ecgSignalData[predictionStartIndex] * amplitudeScaleFactor)
                predictionPath.moveTo(firstPredictionX, firstPredictionY)

                // 连接预测的数据点
                for (i in predictionStartIndex + 1 until maxDataPoints) {
                    val x = i.toFloat() / maxDataPoints * visibleWidth
                    val y = centerY  - (ecgSignalData[i]  * amplitudeScaleFactor)
                    predictionPath.lineTo(x, y)
                }

                // 绘制预测波形（半透明）
                drawPath(
                    path = predictionPath,
                    color = waveformColor.copy(alpha = pendingWaveformAlpha),
                    style = Stroke(width = lineThickness)
                )
            }
        }
    }
}
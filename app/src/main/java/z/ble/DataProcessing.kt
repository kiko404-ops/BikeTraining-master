package z.ble

// 数据处理相关的功能
object DataProcessing {

    // 窗口大小
    private var windowSize = 200

    // 增益值
    private var gain = 0

    // 转换系数 k
    private var conversionCoefficientK = 0f

    // 转换系数 b
    private var conversionCoefficientB = 0f

    // 滤波求和
    private var filterSum = 0f

    // 滤波窗口数组
    private var filterWindow = FloatArray(Constants.FILTER_WINDOW_SIZE)

    // 滤波窗口索引
    private var filterWindowIndex = 0

    // 临时求和
    private var tempSum = 0f

    // 当前样本索引
    private var currentSampleIndex = Constants.SAMPLES_PER_BATCH

    // 处理后的结果列表
    private val processedResults = mutableListOf<Float>()

    // ECG 数据缓冲区
    private val ecgDataBuffer = ArrayList<Float>()

    // 临时结果列表
    private val tempResultList = ArrayList<Float>()

    fun clear() {
        windowSize = 200
        gain = 0
        conversionCoefficientK = 0f
        conversionCoefficientB = 0f
        filterSum = 0f
        filterWindow = FloatArray(Constants.FILTER_WINDOW_SIZE)
        filterWindowIndex = 0
        tempSum = 0f
        currentSampleIndex = Constants.SAMPLES_PER_BATCH
        processedResults.clear()
        ecgDataBuffer.clear()
        tempResultList.clear()
    }

    // 移动平均滤波器
    fun movingAverageFilter(dataList: List<Float>): List<Float> {
        return dataList.map { value ->
            filterSum -= filterWindow[filterWindowIndex]
            filterSum += value
            filterWindow[filterWindowIndex] = value
            filterWindowIndex++
            if (filterWindowIndex == Constants.FILTER_WINDOW_SIZE) filterWindowIndex = 0
            filterSum / Constants.FILTER_WINDOW_SIZE
        }
    }

    // 处理 ECG 数据
    fun processECGData(
        data: ByteArray,
        onOriginalDataReceived: (data: List<Float>) -> Unit,
        onFilteredDataReceived: (data: List<Float>) -> Unit
    ) {
        processBatchData(data)?.let { dataList ->
            onOriginalDataReceived(dataList)
            val filteredData = movingAverageFilter(dataList)
            onFilteredDataReceived(filteredData)
        }
    }

    // 更新窗口大小
    fun updateWindowSize(data: ByteArray) {
        clear()
        windowSize = data[3].toInt() and 0x00FF
        this.gain = windowSize
        updateConversionCoefficients()
    }

    // 处理每批样本数据
    private fun processSampleNumbers(numbers: List<Float>) {
        numbers.forEach { number ->
            tempSum += number
            currentSampleIndex--
            if (currentSampleIndex == 0) {
                processedResults.add(tempSum / Constants.SAMPLES_PER_BATCH)
                tempSum = 0f
                currentSampleIndex = Constants.SAMPLES_PER_BATCH
            }
        }
    }

    // 将十进制值转换为浮点数
    private fun convertToFloat(decimalValue: Int): Float {
        return decimalValue * conversionCoefficientK - conversionCoefficientB
    }

    // 更新转换系数
    private fun updateConversionCoefficients() {
        conversionCoefficientK = Constants.SAMPLE_PERIOD_MULTIPLIER / (Constants.MAX_ADC_VALUE * gain)
        conversionCoefficientB = Constants.SAMPLE_PERIOD_MULTIPLIER / gain
    }

    // 处理批量数据
    fun processBatchData(rawData: ByteArray): List<Float>? {
        val ecgRawData = mutableListOf<Float>()
        var index = 2
        while (index <= rawData.size - 3) {
            val byte1 = rawData[index].toInt() and 0xFF
            val byte2 = rawData[index + 1].toInt() and 0xFF
            val byte3 = rawData[index + 2].toInt() and 0xFF

            val adcValue1 = ((byte1 shl 4) or (byte2 shr 4)) and 0x0FFF
            ecgRawData.add(convertToFloat(adcValue1))

            val adcValue2 = (((byte2 and 0x0F) shl 8) or byte3) and 0x0FFF
            ecgRawData.add(convertToFloat(adcValue2))

            index += 3
        }
        synchronized(ecgDataBuffer) {
        ecgDataBuffer.addAll(ecgRawData)
        val bufferSize = ecgDataBuffer.size
        if (bufferSize >= 128 && bufferSize % 4 == 0) {
            val result = if ((rawData[1].toInt() and 16) != 0) {
                processSampleNumbers((ecgDataBuffer))
                val temp = ArrayList(processedResults)
                processedResults.clear()
                temp
            } else {
                ArrayList(ecgDataBuffer)
            }
            tempResultList.addAll(result)
            val finalResult = ArrayList(tempResultList)
            tempResultList.clear()
            ecgDataBuffer.clear()
            return finalResult
        }
        }
        return null
    }
}
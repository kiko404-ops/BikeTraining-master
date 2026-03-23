package z.data.room

import androidx.room.TypeConverter

/**
 * List转换器，用于Room数据库中List<Long>类型的转换
 */
class ListConverter {

    // 数字列表优化方案
    @TypeConverter
    fun intsToString(list: List<Int>?) = list?.joinToString(",")

    @TypeConverter
    fun stringToInts(data: String?) = data?.split(",")?.map { it.toIntOrNull() }?.filterNotNull()

    @TypeConverter
    fun longsToString(list: List<Long>?) = list?.joinToString(",")

    @TypeConverter
    fun stringToLongs(data: String?) = data?.split(",")?.map { it.toLongOrNull() }?.filterNotNull()
}
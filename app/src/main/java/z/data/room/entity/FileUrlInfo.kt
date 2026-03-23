package z.data.room.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 文件URL信息实体类
 * 用于存储文件上传相关的信息
 */
@Entity
class FileUrlInfo(
    /** 数据库ID */
    @PrimaryKey(autoGenerate = true)  var dbId: Long = 0,

    /** 更新时间戳 */
    var updated: Int = 0,

    /** 本地文件路径 */
    var localFile: String = "",

    /** 网络路径 */
    var netsPath: String = "",

    /** 完整URL */
    var url: String = ""
)

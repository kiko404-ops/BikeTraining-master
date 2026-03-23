package z
enum class Organization(
    // 定义三个不可变字段
    val id: String,
    val organizationCode: String,
    val organizationName: String
) {
    HZ_LINING_SPORTS_PARK(
        id = "1894616542092521474",
        organizationCode = "hzlntty",
        organizationName = "杭州李宁体育园"
    ),
    HANGZHOU_LIANHE_JIANKANG_KEJI_YOUXIANGONGSI(
    id = "319190739940540416",
    organizationCode = "UHKJ",
    organizationName = "杭州联和健康科技有限公司"
    ),
    SHOUDU_TIYU_XUEYUAN(
    id = "1697084174306906113",
    organizationCode = "SDTYXY",
    organizationName = "首都体育学院"
    ),
    SHANXI_SHIXIAOJUEYUAN_ZHIDUI(
    id = "1698583113124331521",
    organizationCode = "SXSXFJYZD",
    organizationName = "陕西省消防救援总队"
    ),
    XIAN_OMNI_JIANKANG_KEJI_YOUXIANGONGSI(
    id = "1698609227326603266",
    organizationCode = "Omni",
    organizationName = "西安欧米尼健康科技有限公司"
    ),
    GUOKANG_QINHUANGDAO_YIYANGKANG_YANGLAOZHONGXIN(
    id = "1701501448065433601",
    organizationCode = "GUOKANG",
    organizationName = "国康秦皇岛医养康养老中心"
    ),
    LIAOCHENG_SHI_GONGAN_JU(
    id = "1727262495103602689",
    organizationCode = "LCGA",
    organizationName = "聊城市公安局"
    ),
    ZHONGGUO_GUANGHE_JITUAN(
    id = "1730402706545266689",
    organizationCode = "CGN",
    organizationName = "中国广核集团（中广核）"
    ),
    TIANJIN_RUIQI_YILIAO(
    id = "1744592268469280769",
    organizationCode = "jrzh",
    organizationName = "天津睿祺医疗"
    ),
    SONGSHANHU(
    id = "1766006355803615233",
    organizationCode = "njyk",
    organizationName = "松山湖"
    ),
    NINGJIN_HEGONG_YANJIUYUAN(
    id = "1783776606691635202",
    organizationCode = "njhgyjy",
    organizationName = "宁津河工研究院"
    ),
    MAIKEWEIER_JIANKANG_KEJI(
    id = "1793898072372260866",
    organizationCode = "gdmkwe",
    organizationName = "麦珂威尔健康科技"
    ),
    CESHI(
    id = "1796311433303142401",
    organizationCode = "guidde",
    organizationName = "测试"
    ),
    AOLILAI(
    id = "1798178002757070850",
    organizationCode = "doit",
    organizationName = "奥力来"
    ),
    HUAIROU_GONGAN_JU(
    id = "1831910248072384514",
    organizationCode = "HRGA",
    organizationName = "怀柔公安局"
    ),
    GUOTI_ZHIHUI(
    id = "1844634084391796737",
    organizationCode = "gtzh",
    organizationName = "国体智慧"
    ),
    EERDUOSI_JIANKANG_TIJIAN_ZHONGXIN(
    id = "1845694324528922625",
    organizationCode = "eeds",
    organizationName = "鄂尔多斯健康体检中心"
    ),
    SICHUAN_XIAOFANG_XUNBAO_ZHIDUI(
    id = "1851155180255461378",
    organizationName = "四川消防训保支队",
    organizationCode = "xf"
    ),
    ZHONGJIN_CIYUN(
        id = "1702515517824221185",
        organizationCode = "JINAXIN",
        organizationName = "中金慈云"
    ),
    Quancheng_Zhongjian(
        id = "1750384793180225538",
        organizationCode = "dgwf",
        organizationName = "全程中建健康管理中心"
    );
}

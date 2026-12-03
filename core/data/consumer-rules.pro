# 消费方（:app）需要保留的规则
#
# kotlinx.serialization 生成的 serializer 直接引用字段名，
# 无需额外的 keep 规则；Gson 时代的 @SerializedName 规则已随依赖移除而删除。

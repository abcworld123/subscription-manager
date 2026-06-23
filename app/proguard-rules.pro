# Gson - 백업 data class 필드명 유지 (JSON 직렬화/역직렬화)
-keep class com.abcworld.submanager.data.backup.** { *; }

# Room - DB 엔티티 필드명 유지
-keep class com.abcworld.submanager.data.db.entity.** { *; }

# exp4j - 리플렉션으로 함수 탐색
-keep class net.objecthunter.exp4j.** { *; }

# Kotlin Serialization / Coroutines
-keepclassmembernames class kotlinx.** { volatile <fields>; }

package com.example.campick.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import com.example.campick.model.CampingItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ─────────────────────────────────────────────
// 즐겨찾기 SQLite 데이터베이스 헬퍼
// ─────────────────────────────────────────────
class FavoriteDbHelper(context: Context) : SQLiteOpenHelper(
    context,
    DB_NAME,
    null,
    DB_VERSION
) {

    companion object {
        private const val DB_NAME = "campick_favorites.db"
        private const val DB_VERSION = 2
        private const val TABLE = "favorites"
        private const val TAG = "FavoriteDbHelper"

        // 컬럼명 상수
        private const val COL_ID = "id"
        private const val COL_CONTENT_ID = "content_id"
        private const val COL_NAME = "name"
        private const val COL_CATEGORY = "category"
        private const val COL_ADDRESS = "address"
        private const val COL_TEL = "tel"
        private const val COL_RESERVATION_URL = "reservation_url"
        private const val COL_THUMBNAIL_URL = "thumbnail_url"
        private const val COL_DO_NM = "do_nm"
        private const val COL_SIGUNGU_NM = "sigungu_nm"
        private const val COL_HAS_PET = "has_pet"
        private const val COL_HAS_SHOWER = "has_shower"
        private const val COL_HAS_POOL = "has_pool"
        private const val COL_HAS_ELEC = "has_elec"
        private const val COL_HAS_WIFI = "has_wifi"
        private const val COL_CREATED_AT = "created_at"
        private const val COL_LINE_INTRO = "line_intro"
        private const val COL_OPER_DE_CL = "oper_de_cl"
        private const val COL_HOMEPAGE = "homepage"
        private const val COL_THEMA_ENVRN_CL = "thema_envrn_cl"
    }

    // DB 최초 생성 시 테이블 구조 정의
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE $TABLE (
                $COL_ID             INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_CONTENT_ID     TEXT UNIQUE NOT NULL,
                $COL_NAME           TEXT NOT NULL,
                $COL_CATEGORY       TEXT,
                $COL_ADDRESS        TEXT,
                $COL_TEL            TEXT,
                $COL_RESERVATION_URL TEXT,
                $COL_THUMBNAIL_URL  TEXT,
                $COL_DO_NM          TEXT,
                $COL_SIGUNGU_NM     TEXT,
                $COL_HAS_PET        INTEGER DEFAULT 0,
                $COL_HAS_SHOWER     INTEGER DEFAULT 0,
                $COL_HAS_POOL       INTEGER DEFAULT 0,
                $COL_HAS_ELEC       INTEGER DEFAULT 0,
                $COL_HAS_WIFI       INTEGER DEFAULT 0,
                $COL_CREATED_AT     TEXT,
                $COL_LINE_INTRO     TEXT,
                $COL_OPER_DE_CL     TEXT,
                $COL_HOMEPAGE       TEXT,
                $COL_THEMA_ENVRN_CL TEXT
            )
        """.trimIndent())
        Log.d(TAG, "즐겨찾기 테이블 생성 완료")
    }

    // DB 버전 업그레이드 시 기존 테이블 삭제 후 재생성
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE")
        onCreate(db)
        Log.d(TAG, "DB 업그레이드 완료: v$oldVersion → v$newVersion")
    }

    // ─────────────────────────────────────────
    // 즐겨찾기 추가
    // 동일 contentId가 이미 있으면 무시(CONFLICT_IGNORE)
    // 반환값: 성공 true / 실패 false
    // ─────────────────────────────────────────
    fun addFavorite(item: CampingItem): Boolean {
        return try {
            val now = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            val values = ContentValues().apply {
                put(COL_CONTENT_ID, item.contentId)
                put(COL_NAME, item.name)
                put(COL_CATEGORY, item.category)
                put(COL_ADDRESS, item.address)
                put(COL_TEL, item.tel)
                put(COL_RESERVATION_URL, item.reservationUrl)
                put(COL_THUMBNAIL_URL, item.thumbnailUrl)
                put(COL_DO_NM, item.doNm)
                put(COL_SIGUNGU_NM, item.sigunguNm)
                // Boolean → 0/1 변환
                put(COL_HAS_PET, if (item.hasPet) 1 else 0)
                put(COL_HAS_SHOWER, if (item.hasShower) 1 else 0)
                put(COL_HAS_POOL, if (item.hasPool) 1 else 0)
                put(COL_HAS_ELEC, if (item.hasElec) 1 else 0)
                put(COL_HAS_WIFI, if (item.hasWifi) 1 else 0)
                put(COL_CREATED_AT, now)
                put(COL_LINE_INTRO, item.lineIntro)
                put(COL_OPER_DE_CL, item.operDeCl)
                put(COL_HOMEPAGE, item.homepage)
                put(COL_THEMA_ENVRN_CL, item.themaEnvrnCl)
            }
            val rowId = writableDatabase.insertWithOnConflict(
                TABLE, null, values, SQLiteDatabase.CONFLICT_IGNORE
            )
            rowId != -1L // -1이면 중복으로 삽입 무시된 것
        } catch (e: Exception) {
            Log.e(TAG, "즐겨찾기 추가 실패 [${item.contentId}]: ${e.message}")
            false
        }
    }

    // ─────────────────────────────────────────
    // 즐겨찾기 삭제
    // 반환값: 삭제된 행이 있으면 true
    // ─────────────────────────────────────────
    fun removeFavorite(contentId: String): Boolean {
        return try {
            val deleted = writableDatabase.delete(
                TABLE,
                "$COL_CONTENT_ID = ?",
                arrayOf(contentId)
            )
            deleted > 0
        } catch (e: Exception) {
            Log.e(TAG, "즐겨찾기 삭제 실패 [$contentId]: ${e.message}")
            false
        }
    }

    // ─────────────────────────────────────────
    // 즐겨찾기 등록 여부 확인
    // ─────────────────────────────────────────
    fun isFavorite(contentId: String): Boolean {
        return try {
            val cursor = readableDatabase.query(
                TABLE,
                arrayOf(COL_CONTENT_ID),        // 존재 여부만 확인하므로 1개 컬럼으로 충분
                "$COL_CONTENT_ID = ?",
                arrayOf(contentId),
                null, null, null
            )
            val exists = cursor.count > 0
            cursor.close()
            exists
        } catch (e: Exception) {
            Log.e(TAG, "즐겨찾기 확인 실패 [$contentId]: ${e.message}")
            false
        }
    }

    // ─────────────────────────────────────────
    // 전체 즐겨찾기 목록 조회 (최신 저장 순 정렬)
    // ─────────────────────────────────────────
    fun getAllFavorites(): List<CampingItem> {
        val list = mutableListOf<CampingItem>()
        return try {
            val cursor = readableDatabase.query(
                TABLE,
                null,                              // 전체 컬럼 조회
                null, null, null, null,
                "$COL_CREATED_AT DESC"             // 최신 저장 순
            )
            while (cursor.moveToNext()) {
                list.add(
                    CampingItem(
                        contentId    = cursor.getString(cursor.getColumnIndexOrThrow(COL_CONTENT_ID)),
                        name         = cursor.getString(cursor.getColumnIndexOrThrow(COL_NAME)),
                        category     = cursor.getString(cursor.getColumnIndexOrThrow(COL_CATEGORY)) ?: "기타",
                        address      = cursor.getString(cursor.getColumnIndexOrThrow(COL_ADDRESS)) ?: "",
                        tel          = cursor.getString(cursor.getColumnIndexOrThrow(COL_TEL)) ?: "",
                        reservationUrl = cursor.getString(cursor.getColumnIndexOrThrow(COL_RESERVATION_URL)) ?: "",
                        thumbnailUrl = cursor.getString(cursor.getColumnIndexOrThrow(COL_THUMBNAIL_URL)) ?: "",
                        imageUrls    = emptyList(),  // 상세화면에서 별도 API 호출로 채움
                        doNm         = cursor.getString(cursor.getColumnIndexOrThrow(COL_DO_NM)) ?: "",
                        sigunguNm    = cursor.getString(cursor.getColumnIndexOrThrow(COL_SIGUNGU_NM)) ?: "",
                        // 0/1 → Boolean 변환
                        hasPet       = cursor.getInt(cursor.getColumnIndexOrThrow(COL_HAS_PET)) == 1,
                        hasShower    = cursor.getInt(cursor.getColumnIndexOrThrow(COL_HAS_SHOWER)) == 1,
                        hasPool      = cursor.getInt(cursor.getColumnIndexOrThrow(COL_HAS_POOL)) == 1,
                        hasElec      = cursor.getInt(cursor.getColumnIndexOrThrow(COL_HAS_ELEC)) == 1,
                        hasWifi      = cursor.getInt(cursor.getColumnIndexOrThrow(COL_HAS_WIFI)) == 1,
                        isFavorite   = true,         // DB에서 불러온 항목은 항상 즐겨찾기 상태
                        lineIntro    = cursor.getString(cursor.getColumnIndexOrThrow(COL_LINE_INTRO)) ?: "",
                        operDeCl     = cursor.getString(cursor.getColumnIndexOrThrow(COL_OPER_DE_CL)) ?: "",
                        homepage     = cursor.getString(cursor.getColumnIndexOrThrow(COL_HOMEPAGE)) ?: "",
                        themaEnvrnCl = cursor.getString(cursor.getColumnIndexOrThrow(COL_THEMA_ENVRN_CL)) ?: ""
                    )
                )
            }
            cursor.close()
            list
        } catch (e: Exception) {
            Log.e(TAG, "즐겨찾기 목록 조회 실패: ${e.message}")
            list
        }
    }
}

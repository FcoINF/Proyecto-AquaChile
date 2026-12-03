package com.duoc.aquaflow.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [AperturaEntity::class, EnvioFaena::class, FragmentoFoto::class], version = 13, exportSchema = true)
abstract class AquaFlowDatabase : RoomDatabase() {
    abstract fun preChequeoDao(): PreChequeoDao
    abstract fun sincronizacionDao(): SincronizacionDao

    companion object {
        // v1 -> v2: agrega las secciones de la faena.
        val MIGRACION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf("checklistJson", "astJson", "encuestaJson", "decisionJson").forEach {
                    db.execSQL("ALTER TABLE aperturas ADD COLUMN $it TEXT")
                }
            }
        }

        val MIGRACION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf("condicionesListas", "embarcacionLista", "comunicacionesOperativas").forEach {
                    db.execSQL("ALTER TABLE aperturas ADD COLUMN $it INTEGER NOT NULL DEFAULT 0")
                }
            }
        }

        val MIGRACION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE aperturas ADD COLUMN cierreJson TEXT")
            }
        }

        // v4 -> v5: distingue "sin responder" (NULL) de "No" (0) en las condiciones iniciales.
        // Los valores antiguos en 0 no permiten saber si hubo una respuesta, así que se migran a NULL.
        val MIGRACION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `aperturas` RENAME TO `aperturas_v4`")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `aperturas` (
                        `id` TEXT NOT NULL,
                        `centroCultivo` TEXT NOT NULL,
                        `fecha` TEXT NOT NULL,
                        `hora` TEXT NOT NULL,
                        `buzoAsignado` TEXT NOT NULL,
                        `supervisorACargo` TEXT NOT NULL,
                        `condicionesListas` INTEGER NOT NULL,
                        `embarcacionLista` INTEGER,
                        `comunicacionesOperativas` INTEGER,
                        `actualizadoEn` INTEGER NOT NULL,
                        `checklistJson` TEXT,
                        `astJson` TEXT,
                        `encuestaJson` TEXT,
                        `decisionJson` TEXT,
                        `cierreJson` TEXT,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `aperturas` (
                        `id`, `centroCultivo`, `fecha`, `hora`, `buzoAsignado`, `supervisorACargo`,
                        `condicionesListas`, `embarcacionLista`, `comunicacionesOperativas`, `actualizadoEn`,
                        `checklistJson`, `astJson`, `encuestaJson`, `decisionJson`, `cierreJson`
                    )
                    SELECT
                        `id`, `centroCultivo`, `fecha`, `hora`, `buzoAsignado`, `supervisorACargo`,
                        `condicionesListas`,
                        CASE WHEN `embarcacionLista` = 1 THEN 1 ELSE NULL END,
                        CASE WHEN `comunicacionesOperativas` = 1 THEN 1 ELSE NULL END,
                        `actualizadoEn`, `checklistJson`, `astJson`, `encuestaJson`, `decisionJson`, `cierreJson`
                    FROM `aperturas_v4`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `aperturas_v4`")
            }
        }

        val MIGRACION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE aperturas ADD COLUMN tareasJson TEXT")
                db.execSQL("ALTER TABLE aperturas ADD COLUMN inicioJson TEXT")
            }
        }

        private val columnasAperturaV7 = mapOf(
            "centroId" to "TEXT NOT NULL DEFAULT ''",
            "buzoId" to "TEXT NOT NULL DEFAULT ''",
            "edadBuzo" to "INTEGER NOT NULL DEFAULT 0",
            "imcBuzo" to "REAL NOT NULL DEFAULT 0",
            "examenPreocupacionalVigente" to "INTEGER",
            "vigenciaExamenPreocupacional" to "TEXT NOT NULL DEFAULT ''",
            "puntajeCalbuco" to "INTEGER",
            "testEsfuerzoVigente" to "INTEGER",
            "vigenciaTestEsfuerzo" to "TEXT NOT NULL DEFAULT ''",
            "buzoEmergenciaDisponible" to "INTEGER",
            "intentosBloqueadosJson" to "TEXT NOT NULL DEFAULT '[]'"
        )

        // Los registros previos quedan explícitamente "sin registrar" y deben reconfirmarse.
        val MIGRACION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                columnasAperturaV7.forEach { (nombre, definicion) ->
                    db.execSQL("ALTER TABLE aperturas ADD COLUMN `$nombre` $definicion")
                }
            }
        }

        // La v7 del commit 17e252c omitía tareasJson y las columnas de la ficha del buzo.
        // Room valida el esquema y actualiza la firma al terminar la migración.
        val MIGRACION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val existentes = db.query("PRAGMA table_info(aperturas)").use { cursor ->
                    val indice = cursor.getColumnIndexOrThrow("name")
                    buildSet {
                        while (cursor.moveToNext()) add(cursor.getString(indice))
                    }
                }
                val columnas = columnasAperturaV7 + ("tareasJson" to "TEXT")
                columnas.forEach { (nombre, definicion) ->
                    if (nombre !in existentes) {
                        db.execSQL("ALTER TABLE aperturas ADD COLUMN `$nombre` $definicion")
                    }
                }
            }
        }

        val MIGRACION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS envios_faena (
                        faena TEXT NOT NULL, cuenta TEXT NOT NULL, servidor TEXT NOT NULL, operacion TEXT NOT NULL,
                        formulario TEXT NOT NULL, estado TEXT NOT NULL, error TEXT, PRIMARY KEY(faena)
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS fragmentos_foto (
                        faena TEXT NOT NULL, ruta TEXT NOT NULL, orden INTEGER NOT NULL, bytes BLOB NOT NULL,
                        PRIMARY KEY(faena, ruta, orden),
                        FOREIGN KEY(faena) REFERENCES envios_faena(faena) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
            }
        }

        val MIGRACION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE aperturas ADD COLUMN meteorologiaJson TEXT")
            }
        }

        val MIGRACION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE aperturas ADD COLUMN planInmersionJson TEXT")
            }
        }

        val MIGRACION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE aperturas ADD COLUMN buzoEmergenciaJson TEXT")
            }
        }

        val MIGRACION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE aperturas ADD COLUMN categoria TEXT NOT NULL DEFAULT 'BASICO_MARISCADOR'"
                )
                db.execSQL("""
                    UPDATE aperturas SET categoria = CASE buzoId
                        WHEN 'BUZO-3' THEN 'INTERMEDIO'
                        WHEN 'BUZO-4' THEN 'INTERMEDIO'
                        WHEN 'BUZO-5' THEN 'AVANZADO'
                        ELSE 'BASICO_MARISCADOR'
                    END
                    WHERE buzoId IN ('BUZO-1', 'BUZO-2', 'BUZO-3', 'BUZO-4', 'BUZO-5')
                """.trimIndent())
            }
        }

        @Volatile private var instancia: AquaFlowDatabase? = null

        fun obtener(context: Context): AquaFlowDatabase = instancia ?: synchronized(this) {
            instancia ?: Room.databaseBuilder(
                context.applicationContext, AquaFlowDatabase::class.java, "aquaflow.db"
            )
                .addMigrations(
                    MIGRACION_1_2, MIGRACION_2_3, MIGRACION_3_4, MIGRACION_4_5,
                    MIGRACION_5_6, MIGRACION_6_7, MIGRACION_7_8, MIGRACION_8_9, MIGRACION_9_10,
                    MIGRACION_10_11, MIGRACION_11_12, MIGRACION_12_13
                )
                .build()
                .also { instancia = it }
        }
    }
}

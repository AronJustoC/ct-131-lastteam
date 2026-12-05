package dev.aron.tareo.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * v2 -> v3: asistencias pasa de CASCADE a RESTRICT (SQLite exige recrear la tabla),
 * agrega horas programadas, estado e índices, y crea incidencias_epp y excepciones.
 * TODO: verificar en emulador con MigrationTestHelper (androidTest); no hay test instrumentado aún.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE `asistencias_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `trabajadorId` INTEGER NOT NULL, " +
                "`obra` TEXT NOT NULL, `fechaIngreso` TEXT NOT NULL, `ingresoReal` TEXT NOT NULL, `salidaReal` TEXT, " +
                "`evidenciaIngreso` TEXT, `evidenciaSalida` TEXT, `jornadaNombre` TEXT NOT NULL DEFAULT 'Diurna', " +
                "`ingresoProgramado` TEXT, `salidaProgramada` TEXT, `estado` TEXT NOT NULL DEFAULT 'CONFIRMADO', " +
                "FOREIGN KEY(`trabajadorId`) REFERENCES `trabajadores`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )",
        )
        db.execSQL(
            "INSERT INTO `asistencias_new` (id, trabajadorId, obra, fechaIngreso, ingresoReal, salidaReal, evidenciaIngreso, " +
                "evidenciaSalida, jornadaNombre) SELECT id, trabajadorId, obra, fechaIngreso, ingresoReal, salidaReal, " +
                "evidenciaIngreso, evidenciaSalida, jornadaNombre FROM `asistencias`",
        )
        db.execSQL("DROP TABLE `asistencias`")
        db.execSQL("ALTER TABLE `asistencias_new` RENAME TO `asistencias`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_asistencias_fechaIngreso` ON `asistencias` (`fechaIngreso`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_asistencias_trabajadorId_salidaReal` ON `asistencias` (`trabajadorId`, `salidaReal`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `incidencias_epp` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `asistenciaId` INTEGER NOT NULL, " +
                "`elemento` TEXT NOT NULL, `estado` TEXT NOT NULL, `nota` TEXT, " +
                "FOREIGN KEY(`asistenciaId`) REFERENCES `asistencias`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_incidencias_epp_asistenciaId` ON `incidencias_epp` (`asistenciaId`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `excepciones` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `trabajadorId` INTEGER NOT NULL, " +
                "`fecha` TEXT NOT NULL, `textoOriginal` TEXT NOT NULL, `interpretacion` TEXT, `estado` TEXT NOT NULL DEFAULT 'PENDIENTE', " +
                "FOREIGN KEY(`trabajadorId`) REFERENCES `trabajadores`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_excepciones_trabajadorId_fecha` ON `excepciones` (`trabajadorId`, `fecha`)")
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE excepciones_new (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                trabajadorId INTEGER,
                fecha TEXT NOT NULL,
                textoOriginal TEXT NOT NULL,
                interpretacion TEXT,
                estado TEXT NOT NULL DEFAULT 'PENDIENTE',
                asistenciaId INTEGER,
                persona TEXT NOT NULL DEFAULT '',
                creada TEXT,
                tipo TEXT,
                minutos INTEGER,
                hora TEXT,
                FOREIGN KEY(trabajadorId) REFERENCES trabajadores(id) ON UPDATE NO ACTION ON DELETE RESTRICT,
                FOREIGN KEY(asistenciaId) REFERENCES asistencias(id) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """,
        )
        db.execSQL(
            """
            INSERT INTO excepciones_new (id, trabajadorId, fecha, textoOriginal, interpretacion, estado, persona)
            SELECT e.id, e.trabajadorId, e.fecha, e.textoOriginal, e.interpretacion, e.estado,
                   COALESCE(t.nombres || ' ' || t.apellidos, '')
            FROM excepciones e LEFT JOIN trabajadores t ON t.id = e.trabajadorId
            """,
        )
        db.execSQL("DROP TABLE excepciones")
        db.execSQL("ALTER TABLE excepciones_new RENAME TO excepciones")
        db.execSQL("CREATE INDEX index_excepciones_trabajadorId_fecha ON excepciones(trabajadorId, fecha)")
        db.execSQL("CREATE INDEX index_excepciones_asistenciaId ON excepciones(asistenciaId)")
        db.execSQL("CREATE INDEX index_excepciones_fecha ON excepciones(fecha)")

        db.execSQL(
            """
            CREATE TABLE disconformidades (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, asistenciaId INTEGER NOT NULL,
                motivo TEXT NOT NULL, comentario TEXT NOT NULL, fecha TEXT NOT NULL, estado TEXT NOT NULL,
                FOREIGN KEY(asistenciaId) REFERENCES asistencias(id) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """,
        )
        db.execSQL("CREATE INDEX index_disconformidades_asistenciaId ON disconformidades(asistenciaId)")
        db.execSQL(
            """
            CREATE TABLE historial_alertas (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, alertaId INTEGER NOT NULL,
                anterior TEXT NOT NULL, nuevo TEXT NOT NULL, responsable TEXT NOT NULL, fecha TEXT NOT NULL,
                FOREIGN KEY(alertaId) REFERENCES disconformidades(id) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """,
        )
        db.execSQL("CREATE INDEX index_historial_alertas_alertaId ON historial_alertas(alertaId)")
    }
}

/** v4 -> v5: tabla rostros (fotos de referencia + embedding opcional). */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `rostros` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `trabajadorId` INTEGER NOT NULL, " +
                "`tipo` TEXT NOT NULL, `ruta` TEXT NOT NULL, `embedding` BLOB, " +
                "FOREIGN KEY(`trabajadorId`) REFERENCES `trabajadores`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )",
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_rostros_trabajadorId_tipo` ON `rostros` (`trabajadorId`, `tipo`)")
    }
}

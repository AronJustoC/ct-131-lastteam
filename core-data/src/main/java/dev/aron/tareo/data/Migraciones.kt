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

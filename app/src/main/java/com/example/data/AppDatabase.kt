package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Inspection::class, RoomEnv::class, InspectionItem::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun inspectionDao(): InspectionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "vistoria_database"
                )
                .addCallback(DatabaseCallback())
                .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                // Raw SQL queries to populate default values during database creation
                db.execSQL("""
                    INSERT INTO inspections (id, title, subtitle, address, date, status, georeferencedLocation, locationTimestamp, inspectorName, inspectorCrea, clientName, clientCpf) VALUES
                    (1, 'Residencial Aurora', 'Apt 402 - Bloco B', 'Av. Central, 1200 - Centro, Curitiba', '24 Out, 14:00', 'PENDENTE', 'Av. das Nações Unidas, 12901 - Brooklin, SP', '14/10/2023 - 15:42', 'Carlos Alberto de Souza', 'CREA-SP: 123.456.789-0', 'Mariana de Oliveira Santos', 'CPF: 987.654.321-00'),
                    (2, 'Condomínio Mirante', 'Casa 12', 'Rua das Palmeiras, 45 - Batel', 'Iniciada há 15m', 'EM_ANDAMENTO', 'Rua das Palmeiras, 45 - Batel', '30/06/2026 - 12:30', 'Carlos Alberto de Souza', 'CREA-SP: 123.456.789-0', 'João Silva', 'CPF: 123.456.789-00'),
                    (3, 'Edifício Horizon', 'Conj. 801', 'Al. Dr. Carlos de Carvalho, 300', 'Finalizada em 23 Out', 'CONCLUIDO', 'Al. Dr. Carlos de Carvalho, 300', '23/10/2025 - 11:15', 'Carlos Alberto de Souza', 'CREA-SP: 123.456.789-0', 'Ana Souza', 'CPF: 456.789.123-00')
                """)

                db.execSQL("""
                    INSERT INTO room_environments (id, inspectionId, name, icon) VALUES
                    (1, 1, 'Sala', 'living'),
                    (2, 1, 'Cozinha', 'kitchen'),
                    (3, 1, 'Quarto 1', 'bed'),
                    (4, 1, 'Banheiro', 'bathroom')
                """)

                db.execSQL("""
                    INSERT INTO inspection_items (roomId, name, status, observations, imageUrls) VALUES
                    (1, 'Pintura das Paredes', 'OK', '', 'https://lh3.googleusercontent.com/aida-public/AB6AXuAN8IP31_HpKWx0i5FABWlI6G446A9UMSZMUblm-_GSX5LLE-5ZECMBFG65lGKay1tF2Dj3VChiUH5xZi4xpGYg9KBCXwJ6bJz18MoVjFTCcWdQfqEj6bV1tOQDqB5ez7__tpugbJskb2x1rwSs8YaCyCUZ6A1jDAbcKRtw0poWhvoNACigbLJazXvnGzVyJiDOSlteRWQ-bY0eqdjvnKXGhhVXTnCFt-7xTt6KCatWXx3-xhB0CvQhQAy-hqd3RTwl5SNsTOEB30ff'),
                    (1, 'Piso e Rodapés', 'OK', '', 'https://lh3.googleusercontent.com/aida-public/AB6AXuAmSXF8c58xqDNMIc6EurotMjQvPR486uDDI7z24-WrqGFS4qsdYCmIHm2hZDbMWQ1jfOJpK976kM6SaIM7-R2G24ch3gTP3X1IEbLKlnZOSCCexm5VMIsZM1vQJgxuhGkRSgNaixZctgDrxGwGhf9gWvp-aDfy7VOT_wNPVp4gQ3gj_wdF7a4dw7KRlGToMHKWOJmPC6hh3Tf0InWUCT_C5GkL1_0-aS_IAk8ld5w_3EjllXyJLcmn8DaehUFZXKboGgWOJHZYqnw2'),
                    (1, 'Janelas e Vidros', 'OK', '', ''),
                    (1, 'Instalação Elétrica', 'OK', '', '')
                """)

                db.execSQL("""
                    INSERT INTO inspection_items (roomId, name, status, observations, imageUrls) VALUES
                    (2, 'Torneira e Pia', 'AGUARDANDO', '', ''),
                    (2, 'Instalação Elétrica', 'AGUARDANDO', '', ''),
                    (2, 'Revestimento Cerâmico', 'OK', '', ''),
                    (2, 'Bancada de Granito', 'OK', '', ''),
                    (2, 'Janelas e Portas', 'OK', '', '')
                """)

                db.execSQL("""
                    INSERT INTO inspection_items (roomId, name, status, observations, imageUrls) VALUES
                    (3, 'Pintura das Paredes', 'AGUARDANDO', '', ''),
                    (3, 'Piso Laminado', 'AGUARDANDO', '', ''),
                    (3, 'Portas e Fechaduras', 'AGUARDANDO', '', ''),
                    (3, 'Instalação Elétrica', 'AGUARDANDO', '', '')
                """)

                db.execSQL("""
                    INSERT INTO inspection_items (roomId, name, status, observations, imageUrls) VALUES
                    (4, 'Vaso Sanitário', 'FALHA', 'Vazamento na base da válvula de descarga.', 'https://lh3.googleusercontent.com/aida-public/AB6AXuBowbT-ppz3h8c2Z4oTP4kEP8vTKxbgTCXriXLayE37Xxpvelf9MY72h5xx3KZW-7VcFN-XnFdfcYC6khmlw0hpsehDx1wXUt-L-hQkjxYfyh2IkB3olwvM4qMCnCq6XQmrx8AbIxke0esfq_hxdT3_9zP6GETyo60g0uy0PH-_a0oWrB16-6JS9B_QDk-uHIvnhT12BJ94rtywIFs2rbmd-pPcHd8sS4RwPFleDSIYz6SPhaAcmWnnO0k5rtN2-ldOZr9VokMoeQH9;https://lh3.googleusercontent.com/aida-public/AB6AXuDf4nR5jMQXGBfdjNKUlTfJfoXA-eoX0XpP0NbQCM2BRiejlaAWs-nzYuzwLaM5DeVSaUgmR9oZggcqPb80VWMDKkBEcuIHfcYryofDFXGp_YlYhKa5lYy9htKVfOYwUvt0YQwHVrOn_mCZh_egAXPOz54Y1uUrf6VTI8rSA5j5a_dRcZpQCC4gyoW77PhS1Mub5J8PI23uHwEc56pi4OAjIEYPzNWrsrZEbUTS9esQaW4AiiVfyALrDCwbvno10hZwGI5JoFchV42l'),
                    (4, 'Pia e Cuba', 'OK', '', ''),
                    (4, 'Box e Chuveiro', 'OK', '', ''),
                    (4, 'Piso e Revestimento', 'OK', '', '')
                """)

                db.execSQL("""
                    INSERT INTO room_environments (id, inspectionId, name, icon) VALUES
                    (5, 2, 'Suíte Principal', 'king_bed'),
                    (6, 2, 'Cozinha Americana', 'countertops'),
                    (7, 2, 'Sala de Estar', 'weekend')
                """)

                db.execSQL("""
                    INSERT INTO inspection_items (roomId, name, status, observations, imageUrls) VALUES
                    (5, 'Pintura e Gesso', 'OK', '', ''),
                    (5, 'Piso de Madeira', 'FALHA', 'Risco profundo perto da porta', 'https://lh3.googleusercontent.com/aida-public/AB6AXuAmSXF8c58xqDNMIc6EurotMjQvPR486uDDI7z24-WrqGFS4qsdYCmIHm2hZDbMWQ1jfOJpK976kM6SaIM7-R2G24ch3gTP3X1IEbLKlnZOSCCexm5VMIsZM1vQJgxuhGkRSgNaixZctgDrxGwGhf9gWvp-aDfy7VOT_wNPVp4gQ3gj_wdF7a4dw7KRlGToMHKWOJmPC6hh3Tf0InWUCT_C5GkL1_0-aS_IAk8ld5w_3EjllXyJLcmn8DaehUFZXKboGgWOJHZYqnw2'),
                    (6, 'Torneira Gourmet', 'OK', '', ''),
                    (6, 'Cerâmica das Paredes', 'FALHA', 'Uma placa trincada abaixo do armário', ''),
                    (7, 'Pintura', 'OK', '', ''),
                    (7, 'Rodapés', 'OK', '', '')
                """)

                db.execSQL("""
                    INSERT INTO room_environments (id, inspectionId, name, icon) VALUES
                    (8, 3, 'Geral', 'living')
                """)

                db.execSQL("""
                    INSERT INTO inspection_items (roomId, name, status, observations, imageUrls) VALUES
                    (8, 'Chaves entregues', 'OK', '', ''),
                    (8, 'Controles dos Portões', 'OK', '', ''),
                    (8, 'Quadro de Luz', 'OK', '', '')
                """)
            }
        }
    }
}

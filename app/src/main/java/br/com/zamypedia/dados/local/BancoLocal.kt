// Arquivo: app/src/main/java/br/com/zamypedia/dados/local/BancoLocal.kt
package br.com.zamypedia.dados.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** O banco de dados que fica dentro do celular. É a "fonte da verdade" do app. */
@Database(entities = [PlantaJardim::class, Registro::class, EnvioPendente::class, PublicacaoRecebida::class], version = 4, exportSchema = true)
abstract class BancoLocal : RoomDatabase() {
    abstract fun plantaJardimDao(): PlantaJardimDao
    abstract fun registroDao(): RegistroDao
    abstract fun zamigosDao(): ZamigosDao

    companion object {
        fun criar(context: Context): BancoLocal =
            // O nome do arquivo continua "zamypedia.db" mesmo com o app renomeado,
            // senão o Android criaria um banco novo e vazio.
            Room.databaseBuilder(context, BancoLocal::class.java, "zamypedia.db")
                .addMigrations(MIGRACAO_1_2, MIGRACAO_2_3, MIGRACAO_3_4)
                .build()

        /**
         * Versão 1 para 2 (segunda entrega): acrescenta os campos dos Blocos 01 e 02
         * e cria a tabela de registros. As plantas já cadastradas são mantidas.
         */
        val MIGRACAO_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf("taxonomia", "luz", "agua", "solo", "nutrientes", "sinais_folhas", "sinais_pragas", "floracao")
                    .forEach { db.execSQL("ALTER TABLE `planta_jardim` ADD COLUMN `$it` TEXT") }
                listOf("desde_ano", "desde_mes", "desde_dia")
                    .forEach { db.execSQL("ALTER TABLE `planta_jardim` ADD COLUMN `$it` INTEGER") }

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `registro` (" +
                        "`id` TEXT NOT NULL, `planta_id` TEXT NOT NULL, `tipo` TEXT NOT NULL, `data` INTEGER NOT NULL, " +
                        "`criado_em` INTEGER NOT NULL, `alterado_em` INTEGER NOT NULL, `apagado` INTEGER NOT NULL, " +
                        "`pendente_envio` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_registro_planta_id` ON `registro` (`planta_id`)")
            }
        }

        /**
         * Versão 3 para 4 (quarta entrega, Zamigos): marca de compartilhado nas plantas e nos registros,
         * a fila de envio e a cópia das publicações recebidas. Nada do que já existe muda.
         */
        val MIGRACAO_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf("planta_jardim", "registro")
                    .forEach { db.execSQL("ALTER TABLE `$it` ADD COLUMN `compartilhado` INTEGER NOT NULL DEFAULT 0") }
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `envio_pendente` (" +
                        "`id` TEXT NOT NULL, `dono_id` TEXT NOT NULL, `pedido_em` INTEGER NOT NULL, PRIMARY KEY(`id`, `dono_id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `publicacao_recebida` (" +
                        "`id` TEXT NOT NULL, `dono_id` TEXT NOT NULL, `autor_id` TEXT NOT NULL, `autor_arroba` TEXT NOT NULL, " +
                        "`autor_nome` TEXT, `autor_foto` TEXT, `tipo` TEXT NOT NULL, `nome_planta` TEXT NOT NULL, " +
                        "`data` INTEGER NOT NULL, `foto` TEXT, `criado_em` INTEGER NOT NULL, `curtidas` INTEGER NOT NULL, " +
                        "`curti` INTEGER NOT NULL, `comentarios` INTEGER NOT NULL, PRIMARY KEY(`id`, `dono_id`))"
                )
            }
        }

        /**
         * Versão 2 para 3 (terceira entrega, feedback da usuária de teste).
         *
         * As caixas de texto livres viraram listas de opções. Como não dá para adivinhar
         * qual opção cada texto antigo quis dizer, tudo o que estava escrito nelas é copiado
         * para o novo campo "Anotações", com o nome do campo antes. Nada se perde.
         *
         * O SQLite dos celulares mais antigos não sabe apagar colunas, por isso a tabela
         * de plantas é recriada: cria a nova, copia os dados, apaga a antiga e troca o nome.
         */
        val MIGRACAO_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Tabela nova de plantas, no formato da versão 3
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `planta_jardim_v3` (" +
                        "`id` TEXT NOT NULL, `dono_id` TEXT NOT NULL, `nome_popular` TEXT NOT NULL, `nome_cientifico` TEXT, " +
                        "`vinculo` TEXT NOT NULL, `foto_caminho` TEXT, `criado_em` INTEGER NOT NULL, `alterado_em` INTEGER NOT NULL, " +
                        "`apagado` INTEGER NOT NULL, `pendente_envio` INTEGER NOT NULL, " +
                        "`reino` TEXT, `filo` TEXT, `classe` TEXT, `ordem` TEXT, `familia` TEXT, `subfamilia` TEXT, " +
                        "`genero` TEXT, `especie` TEXT, " +
                        "`luz` TEXT, `tipo_vaso` TEXT, `drenagem` TEXT, `solo` TEXT, `cobertura` TEXT, `anotacoes` TEXT, " +
                        "`desde_ano` INTEGER, `desde_mes` INTEGER, `desde_dia` INTEGER, " +
                        "`morte_ano` INTEGER, `morte_mes` INTEGER, `morte_dia` INTEGER, `motivo_morte` TEXT, " +
                        "`floracao` TEXT, PRIMARY KEY(`id`))"
                )

                // 2. Junta os textos antigos num só, uma linha por campo preenchido.
                //    Em SQL, 'Luz: ' || NULL dá NULL, e o COALESCE troca esse NULL por texto vazio.
                val camposAntigos = listOf(
                    "taxonomia" to "Taxonomia",
                    "luz" to "Luz",
                    "agua" to "Água",
                    "solo" to "Solo",
                    "nutrientes" to "Nutrientes",
                    "sinais_folhas" to "Sinais nas folhas",
                    "sinais_pragas" to "Pragas e doenças",
                )
                val juncao = camposAntigos.joinToString(" || ") { (coluna, rotulo) ->
                    "COALESCE('$rotulo: ' || NULLIF(TRIM(`$coluna`), '') || char(10), '')"
                }
                val anotacoes = "NULLIF(TRIM($juncao, char(10)), '')"

                // 3. Copia as plantas. Luz e solo começam vazios, porque agora são listas de opções.
                db.execSQL(
                    "INSERT INTO `planta_jardim_v3` (" +
                        "`id`, `dono_id`, `nome_popular`, `nome_cientifico`, `vinculo`, `foto_caminho`, `criado_em`, " +
                        "`alterado_em`, `apagado`, `pendente_envio`, `anotacoes`, `desde_ano`, `desde_mes`, `desde_dia`, `floracao`) " +
                        "SELECT `id`, `dono_id`, `nome_popular`, `nome_cientifico`, `vinculo`, `foto_caminho`, `criado_em`, " +
                        "`alterado_em`, `apagado`, `pendente_envio`, $anotacoes, `desde_ano`, `desde_mes`, `desde_dia`, `floracao` " +
                        "FROM `planta_jardim`"
                )

                // 4. Troca a tabela antiga pela nova
                db.execSQL("DROP TABLE `planta_jardim`")
                db.execSQL("ALTER TABLE `planta_jardim_v3` RENAME TO `planta_jardim`")

                // 5. Registros ganham foto, opções marcadas, título e texto
                listOf("foto_caminho", "opcoes", "titulo", "texto")
                    .forEach { db.execSQL("ALTER TABLE `registro` ADD COLUMN `$it` TEXT") }
            }
        }
    }
}

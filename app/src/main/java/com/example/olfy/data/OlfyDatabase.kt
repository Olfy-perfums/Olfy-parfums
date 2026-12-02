package com.example.olfy.data

import android.content.Context
import android.util.Base64
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

@Database(
    entities = [
        AdmEntity::class, UsuarioEntity::class,
        MarcaEntity::class, CategoriaEntity::class, NotaEntity::class, CategoriaNotaEntity::class,
        ProdutoEntity::class, ProdutoNotaEntity::class, VariacaoEntity::class,
        AdmEstoqueEntity::class, EstoqueMovimentoEntity::class,
        CarrinhoEntity::class, CarrinhoItemEntity::class, FavoritoEntity::class,
        PedidoEntity::class, PedidoItemEntity::class, PagamentoEntity::class,
        QuizResultadoEntity::class, AssinaturaEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class OlfyDatabase : RoomDatabase() {
    abstract fun admDao(): AdmDao
    abstract fun usuarioDao(): UsuarioDao
    abstract fun marcaDao(): MarcaDao
    abstract fun categoriaDao(): CategoriaDao
    abstract fun notaDao(): NotaDao
    abstract fun produtoDao(): ProdutoDao
    abstract fun variacaoDao(): VariacaoDao
    abstract fun estoqueDao(): EstoqueDao
    abstract fun carrinhoDao(): CarrinhoDao
    abstract fun favoritoDao(): FavoritoDao
    abstract fun pedidoDao(): PedidoDao
    abstract fun quizDao(): QuizDao
    abstract fun assinaturaDao(): AssinaturaDao

    companion object {
        @Volatile private var instancia: OlfyDatabase? = null

        /**
         * Abre o banco (criando e populando na primeira vez).
         * Usa allowMainThreadQueries() porque as telas atuais são síncronas e o volume de dados é pequeno.
         * Quando quiser evoluir: mova as chamadas para corrotinas (lifecycleScope + Dispatchers.IO).
         */
        fun get(context: Context): OlfyDatabase = instancia ?: synchronized(this) {
            instancia ?: Room.databaseBuilder(context.applicationContext, OlfyDatabase::class.java, "olfy.db")
                .allowMainThreadQueries()
                // versão 1 -> 2 criou a tabela "assinatura". Em desenvolvimento recriamos o banco (o Seed repopula).
                .fallbackToDestructiveMigration()
                .build()
                .also {
                    instancia = it
                    Seed.popularSeVazio(it, context.applicationContext)
                    // banco recriado (migração destrutiva) com sessão antiga salva: desloga para não apontar para um usuário que não existe mais
                    if (com.example.olfy.Sessao.logado && it.usuarioDao().existe(com.example.olfy.Sessao.usuarioId) == 0)
                        com.example.olfy.Sessao.sair()
                }
        }
    }
}

/** Hash de senha com PBKDF2 + sal aleatório. O banco guarda só o resultado, nunca a senha. */
object Seguranca {
    private const val ITERACOES = 65_536

    fun hash(senha: String): String {
        val sal = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return "$ITERACOES:${b64(sal)}:${b64(pbkdf2(senha, sal, ITERACOES))}"
    }

    fun confere(senha: String, guardado: String): Boolean {
        val p = guardado.split(":")
        if (p.size != 3) return false
        val iter = p[0].toIntOrNull() ?: return false
        val esperado = Base64.decode(p[2], Base64.NO_WRAP)
        val calculado = pbkdf2(senha, Base64.decode(p[1], Base64.NO_WRAP), iter)
        return MessageDigest.isEqual(esperado, calculado)
    }

    private fun b64(b: ByteArray) = Base64.encodeToString(b, Base64.NO_WRAP)

    private fun pbkdf2(senha: String, sal: ByteArray, iter: Int): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
            .generateSecret(PBEKeySpec(senha.toCharArray(), sal, iter, 256))
            .encoded
}

package com.example.olfy.data

import android.content.Context
import com.example.olfy.CatalogoInicial
import com.example.olfy.Produto
import java.util.concurrent.Callable

/**
 * Popula o banco na PRIMEIRA execução, reaproveitando os perfumes que já estão em
 * `CatalogoInicial` (o antigo `Catalogo` do Dados.kt). Roda uma vez só: se já existir
 * categoria no banco, não faz nada.
 *
 * Contas de demonstração criadas aqui (TROQUE/REMOVA antes de publicar o app):
 *   admin   -> admin@olfy.com   / admin123
 *   cliente -> cliente@olfy.com / 123456
 */
object Seed {

    fun popularSeVazio(db: OlfyDatabase, ctx: Context) {
        if (db.categoriaDao().contar() > 0) return
        db.runInTransaction(Callable {
            db.admDao().inserir(
                AdmEntity(nome = "Administrador", email = "admin@olfy.com", senhaHash = Seguranca.hash("admin123"))
            )
            db.usuarioDao().inserir(
                UsuarioEntity(nome = "Cliente Olfy", email = "cliente@olfy.com", senhaHash = Seguranca.hash("123456"))
            )

            listOf(
                CategoriaEntity(nome = "Nichos", descricao = "Perfumes de nicho, exclusivos e raros.",
                    marcasDestaque = "Dior, Carolina Herrera, Xerjoff", imagemRes = "p_homeintense"),
                CategoriaEntity(nome = "Árabes", descricao = "Fragrâncias árabes intensas e marcantes.",
                    marcasDestaque = "Lattafa, Khadlaj, Maison Alhambra", imagemRes = "p_lattafa"),
                CategoriaEntity(nome = "Designers", descricao = "Grandes marcas internacionais.",
                    marcasDestaque = "Calvin Klein, Versace, Givenchy", imagemRes = "p_ckone"),
                CategoriaEntity(nome = "Nacionais", descricao = "Perfumes nacionais de altas qualidade.",
                    marcasDestaque = "Natura, O Boticário, Eudora", imagemRes = "p_luna")
            ).forEach { db.categoriaDao().inserir(it) }

            val destaques = CatalogoInicial.maisVendidos.map { CatalogoInicial.chave(it) }.toSet()
            CatalogoInicial.todos
                .distinctBy { CatalogoInicial.chave(it) }
                .asReversed() // a lista do app ordena por id decrescente: assim a ordem original é mantida
                .forEach { inserirProduto(db, ctx, it, CatalogoInicial.chave(it) in destaques) }
        })
    }

    private fun inserirProduto(db: OlfyDatabase, ctx: Context, p: Produto, destaque: Boolean) {
        val categoria = db.categoriaDao().porNome(p.categoria) ?: return
        val marcaId = db.marcaDao().porNome(p.marca)?.id
            ?: db.marcaDao().inserir(MarcaEntity(nome = p.marca))

        val produtoId = db.produtoDao().inserir(
            ProdutoEntity(
                nome = p.nome,
                marcaId = marcaId,
                categoriaId = categoria.id,
                preco = p.preco,
                descricao = p.descricao,
                tags = p.tags,
                corHex = String.format("#%06X", p.cor and 0xFFFFFF),
                imagemRes = p.img.takeIf { it != 0 }?.let { ctx.resources.getResourceEntryName(it) },
                imagemUri = p.uri,
                destaque = destaque
            )
        )

        p.notasFinal.forEachIndexed { i, nome ->
            val notaId = db.notaDao().porNome(nome)?.id ?: db.notaDao().inserir(NotaEntity(nome = nome))
            db.notaDao().ligarProduto(ProdutoNotaEntity(produtoId, notaId, i))
        }

        // 100 ml = preço cadastrado; 50 ml = 62% (mesma regra que a tela de detalhes já usava)
        p.preco?.let { preco ->
            listOf(100 to preco, 50 to Math.round(preco * 0.62 * 100) / 100.0).forEach { (ml, valor) ->
                val variacaoId = db.variacaoDao().inserir(
                    VariacaoEntity(produtoId = produtoId, tamanhoMl = ml, preco = valor)
                )
                db.estoqueDao().inserir(AdmEstoqueEntity(variacaoId = variacaoId, quantidade = 20))
            }
        }
    }
}

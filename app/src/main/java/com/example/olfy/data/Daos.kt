package com.example.olfy.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

// ------------------------------------------------------- modelos de leitura
// (resultado de JOINs; o Room preenche pelo NOME da coluna/alias)

data class ProdutoView(
    val id: Long,
    val nome: String,
    val marca: String,
    val categoria: String,
    val preco: Double?,
    val descricao: String,
    val tags: String,
    val corHex: String,
    val imagemRes: String?,
    val imagemUri: String?,
    val destaque: Boolean
)

data class ItemCarrinhoView(
    val id: Long,
    val produtoId: Long,
    val variacaoId: Long,
    val tamanhoMl: Int,
    val quantidade: Int,
    val preco: Double,
    val precoAntigo: Double?
)

data class DiaTotal(val dia: String, val total: Double)
data class AssinaturaPlano(val plano: String, val qtd: Int, val receita: Double)
data class AssinaturaLinha(
    val id: Long, val nome: String, val email: String, val plano: String,
    val preco: Double, val status: String, val origem: String, val criadoEm: Long
)
data class VendaProduto(val produtoId: Long?, val nome: String, val marca: String, val vendas: Int)
data class EstoqueBaixo(
    val nome: String, val marca: String,
    @ColumnInfo(name = "tamanho_ml") val tamanhoMl: Int,
    val quantidade: Int,
    @ColumnInfo(name = "quantidade_minima") val quantidadeMinima: Int
)

private const val SELECT_PRODUTO =
    "SELECT p.id AS id, p.nome AS nome, m.nome AS marca, c.nome AS categoria, p.preco AS preco, " +
    "p.descricao AS descricao, p.tags AS tags, p.cor_hex AS corHex, p.imagem_res AS imagemRes, " +
    "p.imagem_uri AS imagemUri, p.destaque AS destaque " +
    "FROM produto p JOIN marca m ON m.id = p.marca_id JOIN categoria c ON c.id = p.categoria_id "

// -------------------------------------------------------------------- ACESSO

@Dao
interface UsuarioDao {
    @Insert fun inserir(u: UsuarioEntity): Long

    /** `login` já normalizado: e-mail em minúsculas ou CPF só com dígitos. */
    @Query("SELECT * FROM usuario WHERE (email = :login OR cpf = :login) AND ativo = 1 LIMIT 1")
    fun porLogin(login: String): UsuarioEntity?

    @Query("SELECT COUNT(*) FROM usuario") fun contar(): Int
    @Query("SELECT COUNT(*) FROM usuario WHERE id = :id") fun existe(id: Long): Int
    @Query("UPDATE usuario SET senha_hash = :hash WHERE id = :id") fun atualizarSenha(id: Long, hash: String)
}

@Dao
interface AdmDao {
    @Insert fun inserir(a: AdmEntity): Long
    @Query("SELECT * FROM adm WHERE email = :email AND ativo = 1 LIMIT 1") fun porEmail(email: String): AdmEntity?
    @Query("UPDATE adm SET senha_hash = :hash WHERE id = :id") fun atualizarSenha(id: Long, hash: String)
}

// ------------------------------------------------------------------ CATÁLOGO

@Dao
interface MarcaDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE) fun inserir(m: MarcaEntity): Long
    @Query("SELECT * FROM marca WHERE nome = :nome LIMIT 1") fun porNome(nome: String): MarcaEntity?
}

@Dao
interface CategoriaDao {
    @Insert fun inserir(c: CategoriaEntity): Long
    @Update fun atualizar(c: CategoriaEntity)
    @Query("DELETE FROM categoria WHERE id = :id") fun excluir(id: Long)
    @Query("SELECT * FROM categoria ORDER BY id") fun todas(): List<CategoriaEntity>
    @Query("SELECT * FROM categoria WHERE ativo = 1 ORDER BY id") fun ativas(): List<CategoriaEntity>
    @Query("SELECT * FROM categoria WHERE nome = :nome LIMIT 1") fun porNome(nome: String): CategoriaEntity?
    @Query("SELECT * FROM categoria WHERE id = :id") fun porId(id: Long): CategoriaEntity?
    @Query("SELECT COUNT(*) FROM categoria") fun contar(): Int
    @Query("SELECT COUNT(*) FROM produto WHERE categoria_id = :id") fun contarProdutos(id: Long): Int
}

@Dao
interface NotaDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE) fun inserir(n: NotaEntity): Long
    @Query("SELECT * FROM nota_olfativa WHERE nome = :nome LIMIT 1") fun porNome(nome: String): NotaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE) fun ligarProduto(l: ProdutoNotaEntity)
    @Query("DELETE FROM produto_nota WHERE produto_id = :produtoId") fun limparProduto(produtoId: Long)
    @Query(
        "SELECT n.nome FROM nota_olfativa n JOIN produto_nota pn ON pn.nota_id = n.id " +
        "WHERE pn.produto_id = :produtoId ORDER BY pn.ordem"
    )
    fun notasDoProduto(produtoId: Long): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE) fun ligarCategoria(l: CategoriaNotaEntity)
    @Query("DELETE FROM categoria_nota WHERE categoria_id = :categoriaId") fun limparCategoria(categoriaId: Long)
    @Query(
        "SELECT n.nome FROM nota_olfativa n JOIN categoria_nota cn ON cn.nota_id = n.id " +
        "WHERE cn.categoria_id = :categoriaId ORDER BY n.id"
    )
    fun notasDaCategoria(categoriaId: Long): List<String>
}

@Dao
interface ProdutoDao {
    @Insert fun inserir(p: ProdutoEntity): Long
    @Update fun atualizar(p: ProdutoEntity)
    @Query("SELECT * FROM produto WHERE id = :id") fun entidade(id: Long): ProdutoEntity?
    @Query("DELETE FROM produto WHERE id = :id") fun excluir(id: Long)
    @Query("UPDATE produto SET ativo = 0, atualizado_em = :agora WHERE id = :id") fun inativar(id: Long, agora: Long)
    @Query("SELECT COUNT(*) FROM pedido_item WHERE produto_id = :id") fun contarVendas(id: Long): Int
    @Query("SELECT COUNT(*) FROM produto") fun contar(): Int

    @Query(SELECT_PRODUTO + "WHERE p.ativo = 1 ORDER BY p.id DESC") fun todos(): List<ProdutoView>
    @Query(SELECT_PRODUTO + "WHERE p.ativo = 1 AND p.destaque = 1 ORDER BY p.id DESC") fun destaques(): List<ProdutoView>
    @Query(SELECT_PRODUTO + "WHERE p.ativo = 1 AND c.nome = :categoria ORDER BY p.id DESC")
    fun porCategoria(categoria: String): List<ProdutoView>

    @Query(SELECT_PRODUTO + "WHERE p.id = :id") fun porId(id: Long): ProdutoView?
    @Query(SELECT_PRODUTO + "WHERE p.ativo = 1 AND p.nome = :nome ORDER BY p.id DESC LIMIT 1")
    fun porNome(nome: String): ProdutoView?
    @Query(SELECT_PRODUTO + "WHERE p.ativo = 1 AND p.nome = :nome AND m.nome = :marca AND p.preco = :preco LIMIT 1")
    fun porNomeMarcaPreco(nome: String, marca: String, preco: Double): ProdutoView?
}

@Dao
interface VariacaoDao {
    @Insert fun inserir(v: VariacaoEntity): Long
    @Query("SELECT * FROM produto_variacao WHERE produto_id = :produtoId AND tamanho_ml = :ml LIMIT 1")
    fun porProdutoTamanho(produtoId: Long, ml: Int): VariacaoEntity?
    @Query("UPDATE produto_variacao SET preco = :preco WHERE id = :id") fun atualizarPreco(id: Long, preco: Double)
}

// ------------------------------------------------------------------- ESTOQUE

@Dao
interface EstoqueDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE) fun inserir(e: AdmEstoqueEntity): Long
    @Insert fun inserirMovimento(m: EstoqueMovimentoEntity): Long

    @Query("SELECT quantidade FROM adm_estoque WHERE variacao_id = :variacaoId")
    fun quantidade(variacaoId: Long): Int?

    /** Baixa só se houver saldo. Retorna 1 se baixou, 0 se não havia estoque suficiente. */
    @Query(
        "UPDATE adm_estoque SET quantidade = quantidade - :qtd, atualizado_em = :agora " +
        "WHERE variacao_id = :variacaoId AND quantidade >= :qtd"
    )
    fun baixar(variacaoId: Long, qtd: Int, agora: Long): Int

    @Query(
        "UPDATE adm_estoque SET quantidade = :qtd, adm_id = :admId, atualizado_em = :agora " +
        "WHERE variacao_id = :variacaoId"
    )
    fun definir(variacaoId: Long, qtd: Int, admId: Long?, agora: Long)

    @Query(
        "SELECT p.nome AS nome, m.nome AS marca, v.tamanho_ml AS tamanho_ml, e.quantidade AS quantidade, " +
        "e.quantidade_minima AS quantidade_minima FROM adm_estoque e " +
        "JOIN produto_variacao v ON v.id = e.variacao_id JOIN produto p ON p.id = v.produto_id " +
        "JOIN marca m ON m.id = p.marca_id WHERE e.quantidade <= e.quantidade_minima AND p.ativo = 1 " +
        "ORDER BY e.quantidade"
    )
    fun baixo(): List<EstoqueBaixo>
}

// ------------------------------------------------------ CARRINHO E FAVORITOS

@Dao
interface CarrinhoDao {
    @Query("SELECT * FROM carrinho WHERE usuario_id = :usuarioId AND status = 'ABERTO' ORDER BY id DESC LIMIT 1")
    fun aberto(usuarioId: Long): CarrinhoEntity?
    @Insert fun inserir(c: CarrinhoEntity): Long

    @Query(
        "SELECT ci.id AS id, p.id AS produtoId, v.id AS variacaoId, v.tamanho_ml AS tamanhoMl, " +
        "ci.quantidade AS quantidade, ci.preco_unitario AS preco, ci.preco_antigo AS precoAntigo " +
        "FROM carrinho_item ci JOIN produto_variacao v ON v.id = ci.variacao_id " +
        "JOIN produto p ON p.id = v.produto_id WHERE ci.carrinho_id = :carrinhoId ORDER BY ci.id"
    )
    fun itens(carrinhoId: Long): List<ItemCarrinhoView>

    @Query("SELECT * FROM carrinho_item WHERE carrinho_id = :carrinhoId AND variacao_id = :variacaoId LIMIT 1")
    fun itemPorVariacao(carrinhoId: Long, variacaoId: Long): CarrinhoItemEntity?
    @Insert fun inserirItem(i: CarrinhoItemEntity): Long
    @Query("UPDATE carrinho_item SET quantidade = :qtd WHERE id = :itemId") fun atualizarQtd(itemId: Long, qtd: Int)
    @Query("DELETE FROM carrinho_item WHERE id = :itemId") fun removerItem(itemId: Long)
    @Query("DELETE FROM carrinho_item WHERE carrinho_id = :carrinhoId") fun limpar(carrinhoId: Long)
    @Query("UPDATE carrinho SET atualizado_em = :agora WHERE id = :carrinhoId") fun tocar(carrinhoId: Long, agora: Long)
}

@Dao
interface FavoritoDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE) fun inserir(f: FavoritoEntity)
    @Query("DELETE FROM favorito WHERE usuario_id = :usuarioId AND produto_id = :produtoId")
    fun remover(usuarioId: Long, produtoId: Long)
    @Query("SELECT COUNT(*) FROM favorito WHERE usuario_id = :usuarioId AND produto_id = :produtoId")
    fun existe(usuarioId: Long, produtoId: Long): Int
    @Query(
        "SELECT p.id AS id, p.nome AS nome, m.nome AS marca, c.nome AS categoria, p.preco AS preco, " +
        "p.descricao AS descricao, p.tags AS tags, p.cor_hex AS corHex, p.imagem_res AS imagemRes, " +
        "p.imagem_uri AS imagemUri, p.destaque AS destaque FROM favorito f JOIN produto p ON p.id = f.produto_id " +
        "JOIN marca m ON m.id = p.marca_id JOIN categoria c ON c.id = p.categoria_id " +
        "WHERE f.usuario_id = :usuarioId AND p.ativo = 1 ORDER BY f.criado_em DESC"
    )
    fun doUsuario(usuarioId: Long): List<ProdutoView>
}

// ------------------------------------------------------------------- PEDIDOS

@Dao
interface PedidoDao {
    @Insert fun inserir(p: PedidoEntity): Long
    @Insert fun inserirItem(i: PedidoItemEntity): Long
    @Insert fun inserirPagamento(p: PagamentoEntity): Long

    @Query("SELECT MAX(numero) FROM pedido") fun maiorNumero(): Int?
    @Query("SELECT * FROM pedido WHERE usuario_id = :usuarioId ORDER BY id DESC LIMIT 1")
    fun ultimoDoUsuario(usuarioId: Long): PedidoEntity?
    @Query("SELECT * FROM pedido WHERE usuario_id = :usuarioId ORDER BY id DESC")
    fun doUsuario(usuarioId: Long): List<PedidoEntity>
    @Query("SELECT * FROM pedido_item WHERE pedido_id = :pedidoId ORDER BY id") fun itens(pedidoId: Long): List<PedidoItemEntity>
    @Query("UPDATE pedido SET status = :status, atualizado_em = :agora WHERE id = :id")
    fun atualizarStatus(id: Long, status: String, agora: Long)

    // ---- números do dashboard administrativo
    @Query("SELECT SUM(total) FROM pedido WHERE status <> 'CANCELADO'") fun totalVendido(): Double?
    @Query("SELECT COUNT(*) FROM pedido") fun contar(): Int

    @Query(
        "SELECT strftime('%d/%m', criado_em / 1000, 'unixepoch', 'localtime') AS dia, SUM(total) AS total " +
        "FROM pedido WHERE criado_em >= :desde AND status <> 'CANCELADO' GROUP BY dia ORDER BY MIN(criado_em)"
    )
    fun vendasPorDia(desde: Long): List<DiaTotal>

    @Query(
        "SELECT pi.produto_id AS produtoId, pi.nome_produto AS nome, pi.marca AS marca, " +
        "SUM(pi.quantidade) AS vendas FROM pedido_item pi JOIN pedido p ON p.id = pi.pedido_id " +
        "WHERE p.status <> 'CANCELADO' GROUP BY pi.produto_id, pi.nome_produto, pi.marca " +
        "ORDER BY vendas DESC LIMIT :limite"
    )
    fun maisVendidos(limite: Int): List<VendaProduto>
}

// ---------------------------------------------------------------------- QUIZ

@Dao
interface QuizDao {
    @Insert fun inserir(q: QuizResultadoEntity): Long
    @Query("SELECT * FROM quiz_resultado WHERE usuario_id = :usuarioId ORDER BY id DESC LIMIT 1")
    fun ultimo(usuarioId: Long): QuizResultadoEntity?
}


// ------------------------------------------------------------- ASSINATURAS

@Dao
interface AssinaturaDao {
    @Insert fun inserir(a: AssinaturaEntity): Long

    @Query("SELECT * FROM assinatura WHERE usuario_id = :uid AND status = 'ATIVA' ORDER BY id DESC LIMIT 1")
    fun ativaDoUsuario(uid: Long): AssinaturaEntity?

    @Query("UPDATE assinatura SET status = 'CANCELADA', cancelado_em = :agora WHERE usuario_id = :uid AND status = 'ATIVA'")
    fun cancelarDoUsuario(uid: Long, agora: Long)

    // ---- números do painel administrativo
    @Query("SELECT COUNT(*) FROM assinatura WHERE status = 'ATIVA'") fun contarAtivas(): Int
    @Query("SELECT COUNT(*) FROM assinatura WHERE status = 'CANCELADA'") fun contarCanceladas(): Int
    @Query("SELECT COUNT(*) FROM assinatura") fun contarTodas(): Int
    @Query("SELECT COUNT(*) FROM assinatura WHERE criado_em >= :desde") fun novasDesde(desde: Long): Int
    /** Receita mensal recorrente (MRR) = soma dos preços das assinaturas ativas. */
    @Query("SELECT COALESCE(SUM(preco), 0) FROM assinatura WHERE status = 'ATIVA'") fun receitaMensal(): Double

    @Query("SELECT plano AS plano, COUNT(*) AS qtd, SUM(preco) AS receita FROM assinatura WHERE status = 'ATIVA' GROUP BY plano ORDER BY qtd DESC")
    fun porPlano(): List<AssinaturaPlano>

    @Query(
        "SELECT a.id AS id, u.nome AS nome, u.email AS email, a.plano AS plano, a.preco AS preco, " +
        "a.status AS status, a.origem AS origem, a.criado_em AS criadoEm " +
        "FROM assinatura a JOIN usuario u ON u.id = a.usuario_id ORDER BY a.id DESC"
    )
    fun lista(): List<AssinaturaLinha>
}

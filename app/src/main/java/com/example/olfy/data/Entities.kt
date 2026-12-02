package com.example.olfy.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

private const val CASCADE = ForeignKey.CASCADE
private const val RESTRICT = ForeignKey.RESTRICT
private const val SET_NULL = ForeignKey.SET_NULL

object StatusPedido {
    const val PAGAMENTO_APROVADO = "PAGAMENTO_APROVADO"
    const val EM_PREPARACAO = "EM_PREPARACAO"
    const val ENVIADO = "ENVIADO"
    const val ENTREGUE = "ENTREGUE"
    const val CANCELADO = "CANCELADO"
}

// ------------------------------------------------------------------ ACESSO

@Entity(tableName = "adm", indices = [Index(value = ["email"], unique = true)])
data class AdmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String,
    val email: String,
    @ColumnInfo(name = "senha_hash") val senhaHash: String,
    val ativo: Boolean = true,
    @ColumnInfo(name = "criado_em") val criadoEm: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "usuario",
    indices = [Index(value = ["email"], unique = true), Index(value = ["cpf"], unique = true)]
)
data class UsuarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String,
    val email: String,
    val cpf: String? = null,
    val telefone: String? = null,
    @ColumnInfo(name = "senha_hash") val senhaHash: String,
    val ativo: Boolean = true,
    @ColumnInfo(name = "criado_em") val criadoEm: Long = System.currentTimeMillis()
)

// ---------------------------------------------------------------- CATÁLOGO

@Entity(tableName = "marca", indices = [Index(value = ["nome"], unique = true)])
data class MarcaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String
)

@Entity(tableName = "categoria", indices = [Index(value = ["nome"], unique = true)])
data class CategoriaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String,
    val descricao: String = "",
    val ativo: Boolean = true,
    @ColumnInfo(name = "marcas_destaque") val marcasDestaque: String = "",
    @ColumnInfo(name = "imagem_res") val imagemRes: String? = null
)

@Entity(tableName = "nota_olfativa", indices = [Index(value = ["nome"], unique = true)])
data class NotaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String
)

@Entity(
    tableName = "categoria_nota",
    primaryKeys = ["categoria_id", "nota_id"],
    foreignKeys = [
        ForeignKey(CategoriaEntity::class, ["id"], ["categoria_id"], onDelete = CASCADE),
        ForeignKey(NotaEntity::class, ["id"], ["nota_id"], onDelete = CASCADE)
    ],
    indices = [Index("nota_id")]
)
data class CategoriaNotaEntity(
    @ColumnInfo(name = "categoria_id") val categoriaId: Long,
    @ColumnInfo(name = "nota_id") val notaId: Long
)

@Entity(
    tableName = "produto",
    foreignKeys = [
        ForeignKey(MarcaEntity::class, ["id"], ["marca_id"], onDelete = RESTRICT),
        ForeignKey(CategoriaEntity::class, ["id"], ["categoria_id"], onDelete = RESTRICT)
    ],
    indices = [
        Index("marca_id"),
        Index("categoria_id"),
        Index(value = ["nome", "marca_id", "categoria_id"], unique = true)
    ]
)
data class ProdutoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String,
    @ColumnInfo(name = "marca_id") val marcaId: Long,
    @ColumnInfo(name = "categoria_id") val categoriaId: Long,
    val preco: Double? = null,
    val descricao: String = "",
    val tags: String = "",
    @ColumnInfo(name = "cor_hex") val corHex: String = "#F4B6C2",
    @ColumnInfo(name = "imagem_res") val imagemRes: String? = null,
    @ColumnInfo(name = "imagem_uri") val imagemUri: String? = null,
    val destaque: Boolean = false,
    val ativo: Boolean = true,
    @ColumnInfo(name = "criado_em") val criadoEm: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "atualizado_em") val atualizadoEm: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "produto_nota",
    primaryKeys = ["produto_id", "nota_id"],
    foreignKeys = [
        ForeignKey(ProdutoEntity::class, ["id"], ["produto_id"], onDelete = CASCADE),
        ForeignKey(NotaEntity::class, ["id"], ["nota_id"], onDelete = CASCADE)
    ],
    indices = [Index("nota_id")]
)
data class ProdutoNotaEntity(
    @ColumnInfo(name = "produto_id") val produtoId: Long,
    @ColumnInfo(name = "nota_id") val notaId: Long,
    val ordem: Int = 0
)

@Entity(
    tableName = "produto_variacao",
    foreignKeys = [ForeignKey(ProdutoEntity::class, ["id"], ["produto_id"], onDelete = CASCADE)],
    indices = [Index(value = ["produto_id", "tamanho_ml"], unique = true)]
)
data class VariacaoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "produto_id") val produtoId: Long,
    @ColumnInfo(name = "tamanho_ml") val tamanhoMl: Int,
    val preco: Double,
    val ativo: Boolean = true
)

// ----------------------------------------------------------------- ESTOQUE

@Entity(
    tableName = "adm_estoque",
    foreignKeys = [
        ForeignKey(VariacaoEntity::class, ["id"], ["variacao_id"], onDelete = CASCADE),
        ForeignKey(AdmEntity::class, ["id"], ["adm_id"], onDelete = SET_NULL)
    ],
    indices = [Index(value = ["variacao_id"], unique = true), Index("adm_id")]
)
data class AdmEstoqueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "variacao_id") val variacaoId: Long,
    val quantidade: Int = 0,
    @ColumnInfo(name = "quantidade_minima") val quantidadeMinima: Int = 3,
    @ColumnInfo(name = "preco_custo") val precoCusto: Double? = null,
    @ColumnInfo(name = "adm_id") val admId: Long? = null,
    @ColumnInfo(name = "atualizado_em") val atualizadoEm: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "estoque_movimento",
    foreignKeys = [
        ForeignKey(VariacaoEntity::class, ["id"], ["variacao_id"], onDelete = CASCADE),
        ForeignKey(AdmEntity::class, ["id"], ["adm_id"], onDelete = SET_NULL)
    ],
    indices = [Index("variacao_id"), Index("adm_id")]
)
data class EstoqueMovimentoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "variacao_id") val variacaoId: Long,
    val tipo: String,                       // ENTRADA | SAIDA | AJUSTE
    val quantidade: Int,
    val motivo: String = "",
    @ColumnInfo(name = "pedido_id") val pedidoId: Long? = null,
    @ColumnInfo(name = "adm_id") val admId: Long? = null,
    @ColumnInfo(name = "criado_em") val criadoEm: Long = System.currentTimeMillis()
)

// ---------------------------------------------------- CARRINHO E FAVORITOS

@Entity(
    tableName = "carrinho",
    foreignKeys = [ForeignKey(UsuarioEntity::class, ["id"], ["usuario_id"], onDelete = CASCADE)],
    indices = [Index("usuario_id")]
)
data class CarrinhoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "usuario_id") val usuarioId: Long,
    val status: String = "ABERTO",
    @ColumnInfo(name = "criado_em") val criadoEm: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "atualizado_em") val atualizadoEm: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "carrinho_item",
    foreignKeys = [
        ForeignKey(CarrinhoEntity::class, ["id"], ["carrinho_id"], onDelete = CASCADE),
        ForeignKey(VariacaoEntity::class, ["id"], ["variacao_id"], onDelete = CASCADE)
    ],
    indices = [Index(value = ["carrinho_id", "variacao_id"], unique = true), Index("variacao_id")]
)
data class CarrinhoItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "carrinho_id") val carrinhoId: Long,
    @ColumnInfo(name = "variacao_id") val variacaoId: Long,
    val quantidade: Int,
    @ColumnInfo(name = "preco_unitario") val precoUnitario: Double,
    @ColumnInfo(name = "preco_antigo") val precoAntigo: Double? = null
)

@Entity(
    tableName = "favorito",
    primaryKeys = ["usuario_id", "produto_id"],
    foreignKeys = [
        ForeignKey(UsuarioEntity::class, ["id"], ["usuario_id"], onDelete = CASCADE),
        ForeignKey(ProdutoEntity::class, ["id"], ["produto_id"], onDelete = CASCADE)
    ],
    indices = [Index("produto_id")]
)
data class FavoritoEntity(
    @ColumnInfo(name = "usuario_id") val usuarioId: Long,
    @ColumnInfo(name = "produto_id") val produtoId: Long,
    @ColumnInfo(name = "criado_em") val criadoEm: Long = System.currentTimeMillis()
)

// ------------------------------------------------------ PEDIDOS E PAGAMENTO

@Entity(
    tableName = "pedido",
    foreignKeys = [ForeignKey(UsuarioEntity::class, ["id"], ["usuario_id"], onDelete = RESTRICT)],
    indices = [
        Index(value = ["numero"], unique = true),
        Index("usuario_id"),
        Index("criado_em")
    ]
)
data class PedidoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val numero: Int,
    @ColumnInfo(name = "usuario_id") val usuarioId: Long,
    val status: String = StatusPedido.PAGAMENTO_APROVADO,
    val subtotal: Double,
    val desconto: Double = 0.0,
    val frete: Double = 0.0,
    val total: Double,
    @ColumnInfo(name = "metodo_pagamento") val metodoPagamento: String,
    @ColumnInfo(name = "criado_em") val criadoEm: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "atualizado_em") val atualizadoEm: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "pedido_item",
    foreignKeys = [
        ForeignKey(PedidoEntity::class, ["id"], ["pedido_id"], onDelete = CASCADE),
        ForeignKey(ProdutoEntity::class, ["id"], ["produto_id"], onDelete = SET_NULL),
        ForeignKey(VariacaoEntity::class, ["id"], ["variacao_id"], onDelete = SET_NULL)
    ],
    indices = [Index("pedido_id"), Index("produto_id"), Index("variacao_id")]
)
data class PedidoItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "pedido_id") val pedidoId: Long,
    @ColumnInfo(name = "produto_id") val produtoId: Long?,
    @ColumnInfo(name = "variacao_id") val variacaoId: Long?,
    @ColumnInfo(name = "nome_produto") val nomeProduto: String,
    val marca: String,
    @ColumnInfo(name = "tamanho_ml") val tamanhoMl: Int,
    @ColumnInfo(name = "preco_unitario") val precoUnitario: Double,
    val quantidade: Int
)

@Entity(
    tableName = "pagamento",
    foreignKeys = [ForeignKey(PedidoEntity::class, ["id"], ["pedido_id"], onDelete = CASCADE)],
    indices = [Index("pedido_id")]
)
data class PagamentoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "pedido_id") val pedidoId: Long,
    val metodo: String,                     // CARTAO | PIX | BOLETO
    val status: String = "APROVADO",
    val valor: Double,
    val pais: String = "Brasil",
    @ColumnInfo(name = "cartao_final") val cartaoFinal: String? = null,  // só 4 dígitos
    @ColumnInfo(name = "criado_em") val criadoEm: Long = System.currentTimeMillis()
)

// -------------------------------------------------------------------- QUIZ

@Entity(
    tableName = "quiz_resultado",
    foreignKeys = [ForeignKey(UsuarioEntity::class, ["id"], ["usuario_id"], onDelete = CASCADE)],
    indices = [Index("usuario_id")]
)
data class QuizResultadoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "usuario_id") val usuarioId: Long,
    val familia: Int,
    val ocasiao: Int,
    val intensidade: Int,
    val clima: Int,
    val personalidade: Int,
    val preferencia: Int,
    val perfil: String,
    @ColumnInfo(name = "criado_em") val criadoEm: Long = System.currentTimeMillis()
)


// ------------------------------------------------------------ ASSINATURAS (Clube Olfy)

/** Uma linha por assinatura contratada. Ao cancelar, a linha fica (status CANCELADA) para o histórico/relatórios. */
@Entity(
    tableName = "assinatura",
    foreignKeys = [
        ForeignKey(entity = UsuarioEntity::class, parentColumns = ["id"], childColumns = ["usuario_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("usuario_id"), Index("status")]
)
data class AssinaturaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "usuario_id") val usuarioId: Long,
    val plano: String,                       // essencial | premium | luxo
    val preco: Double,                       // valor mensal na contratação
    val status: String = "ATIVA",            // ATIVA | CANCELADA
    val origem: String = "STRIPE",           // STRIPE | DEMO
    @ColumnInfo(name = "servidor_id") val servidorId: Int = -1,
    @ColumnInfo(name = "criado_em") val criadoEm: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "cancelado_em") val canceladoEm: Long? = null
)

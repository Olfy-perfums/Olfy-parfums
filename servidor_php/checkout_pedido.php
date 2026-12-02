<?php
require __DIR__ . '/lib.php';
// POST {email, endereco, itens:[{nome, marca, tamanho, preco, qtd}]}  ->  {pedido_id, url}
try {
    $in = entrada();
    $email = trim($in['email'] ?? '');
    $itens = $in['itens'] ?? [];
    if (!filter_var($email, FILTER_VALIDATE_EMAIL)) json_out(['erro' => 'E-mail inválido'], 400);
    if (!is_array($itens) || !$itens) json_out(['erro' => 'Carrinho vazio'], 400);

    $linhas = []; $total = 0; $i = 0; $limpos = [];
    foreach ($itens as $it) {
        $qtd = max(1, (int)($it['qtd'] ?? 1));
        $cent = (int) round(((float)($it['preco'] ?? 0)) * 100);
        if ($cent < 50) json_out(['erro' => 'Preço inválido'], 400);
        $nome = mb_substr(trim(($it['nome'] ?? 'Perfume') . ' ' . ($it['tamanho'] ?? '')), 0, 120);
        $produto = ['name' => $nome];
        $marca = trim((string)($it['marca'] ?? ''));
        if ($marca !== '') $produto['description'] = $marca;   // o Stripe recusa description vazia
        $linhas["line_items"][$i] = [
            'quantity' => $qtd,
            'price_data' => ['currency' => 'brl', 'unit_amount' => $cent, 'product_data' => $produto],
        ];
        $total += $cent * $qtd; $i++;
        $limpos[] = ['nome' => $it['nome'] ?? '', 'marca' => $it['marca'] ?? '', 'tamanho' => $it['tamanho'] ?? '', 'preco' => $cent / 100, 'qtd' => $qtd];
    }
    $pdo = db();
    $pdo->prepare("INSERT INTO pedidos (email,total_centavos,status,itens_json,endereco,criado_em) VALUES (?,?,?,?,?,?)")
        ->execute([$email, $total, 'pendente', json_encode($limpos, JSON_UNESCAPED_UNICODE), (string)($in['endereco'] ?? ''), agora()]);
    $id = (int)$pdo->lastInsertId();

    $params = $linhas + [
        'mode' => 'payment',
        'customer_email' => $email,
        'client_reference_id' => (string)$id,
        'success_url' => cfg('base_url') . '/retorno.php?ok=1&pedido=' . $id,
        'cancel_url'  => cfg('base_url') . '/retorno.php?ok=0&pedido=' . $id,
        'metadata' => ['pedido_id' => (string)$id],
    ];
    $s = stripe('POST', '/v1/checkout/sessions', $params);
    $pdo->prepare("UPDATE pedidos SET stripe_session=? WHERE id=?")->execute([$s['id'], $id]);
    json_out(['pedido_id' => $id, 'url' => $s['url']]);
} catch (Throwable $e) {
    json_out(['erro' => $e->getMessage()], 500);
}

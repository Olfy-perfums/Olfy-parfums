<?php
require __DIR__ . '/lib.php';
// Painel simples: define código de rastreio e (modo manual) adiciona eventos.
// Acesse: http://localhost/olfy/admin_despachar.php?token=SUA_SENHA
if (($_GET['token'] ?? $_POST['token'] ?? '') !== cfg('admin_token')) { http_response_code(403); exit('Acesso negado'); }
$pdo = db(); $tk = htmlspecialchars($_GET['token'] ?? $_POST['token']);
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $id = (int)$_POST['id'];
    if (!empty($_POST['codigo']))
        $pdo->prepare("UPDATE pedidos SET codigo_rastreio=?, transportadora=? WHERE id=?")
            ->execute([trim($_POST['codigo']), trim($_POST['transportadora'] ?? 'Correios'), $id]);
    if (!empty($_POST['evento']))
        $pdo->prepare("INSERT INTO rastreio_eventos (pedido_id,data,status,local) VALUES (?,?,?,?)")
            ->execute([$id, agora(), trim($_POST['evento']), trim($_POST['local'] ?? '')]);
}
echo "<meta charset=utf-8><h2>Pedidos pagos</h2><table border=1 cellpadding=6>";
foreach ($pdo->query("SELECT * FROM pedidos WHERE status='pago' ORDER BY id DESC") as $p) {
    echo "<tr><td>#{$p['id']}<br>{$p['email']}</td><td>R$ " . number_format($p['total_centavos']/100, 2, ',', '.') . "</td><td>
    <form method=post><input type=hidden name=token value='$tk'><input type=hidden name=id value={$p['id']}>
    Código: <input name=codigo value='" . htmlspecialchars((string)$p['codigo_rastreio']) . "'> Transp.: <input name=transportadora value='" . htmlspecialchars($p['transportadora'] ?: 'Correios') . "' size=8><br>
    Evento: <input name=evento> Local: <input name=local> <button>Salvar</button></form></td></tr>";
}
echo "</table>";

<?php
require __DIR__ . '/lib.php';
// GET ?id=N  ou  ?email=x  -> assinatura mais recente
try {
    $pdo = db();
    if (isset($_GET['id'])) { $st = $pdo->prepare("SELECT * FROM assinaturas WHERE id=?"); $st->execute([(int)$_GET['id']]); }
    else { $st = $pdo->prepare("SELECT * FROM assinaturas WHERE email=? AND status IN ('ativa','pendente') ORDER BY (status='ativa') DESC, id DESC LIMIT 1"); $st->execute([trim($_GET['email'] ?? '')]); }
    $a = $st->fetch();
    if (!$a) json_out(['status' => 'nenhuma']);
    if ($a['status'] === 'pendente' && $a['stripe_session']) {
        try { aplicar_sessao(stripe('GET', '/v1/checkout/sessions/' . $a['stripe_session'])); } catch (Throwable $e) {}
        $st = $pdo->prepare("SELECT * FROM assinaturas WHERE id=?"); $st->execute([$a['id']]); $a = $st->fetch();
    }
    json_out(['id' => (int)$a['id'], 'plano' => $a['plano'], 'status' => $a['status'], 'nome' => $PLANOS[$a['plano']]['nome'] ?? $a['plano']]);
} catch (Throwable $e) { json_out(['erro' => $e->getMessage()], 500); }

<?php $ok = ($_GET['ok'] ?? '0') === '1'; ?>
<!doctype html><html lang="pt-BR"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Olfy</title><style>body{font-family:sans-serif;text-align:center;padding:48px 24px;background:#faf7f2;color:#2b2b2b}
h1{color:<?= $ok ? '#2e7d32' : '#b71c1c' ?>}</style></head><body>
<h1><?= $ok ? 'Pagamento recebido!' : 'Pagamento cancelado' ?></h1>
<p><?= $ok ? 'Obrigado! Volte ao aplicativo Olfy para acompanhar seu pedido.' : 'Nada foi cobrado. Volte ao aplicativo para tentar novamente.' ?></p>
</body></html>

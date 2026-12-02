<?php
// ===== CONFIGURAÇÃO DO SERVIDOR OLFY =====
// Preencha com suas chaves de TESTE do Stripe (dashboard.stripe.com/test/apikeys)
return [
    // Banco: MySQL (XAMPP) por padrão. Para testes sem MySQL use 'sqlite:/caminho/olfy.db'
    'db_dsn'  => getenv('OLFY_DB_DSN')  ?: 'mysql:host=127.0.0.1;dbname=olfy;charset=utf8mb4', // sem MySQL, cai sozinho para SQLite
    'db_user' => getenv('OLFY_DB_USER') ?: 'root',
    'db_pass' => getenv('OLFY_DB_PASS') ?: '',

    // Stripe (a chave secreta NUNCA vai para o app)
    'stripe_secret'  => getenv('STRIPE_SECRET')  ?: 'sk_test_51UfTMXCDhNFw2CQ8K95cYbL8ouTK2vDXLkGEmVn72l3IFRIMiHxI1RSGj2GKjFIqDcMIMwpzAFZQxHtEBz1waUIy00VIf9kpMU',
    'stripe_webhook' => getenv('STRIPE_WEBHOOK') ?: 'whsec_COLE_O_SEGREDO_DO_WEBHOOK',
    'stripe_base'    => getenv('STRIPE_BASE')    ?: 'https://api.stripe.com',

    // URL pública deste servidor (usada nas páginas de retorno do Stripe)
    'base_url' => getenv('OLFY_BASE_URL') ?: 'http://10.0.2.2/olfy',

    // Rastreio: 'demo' (linha do tempo simulada), 'linketrack' (API real) ou 'manual' (eventos no painel)
    'rastreio_provider' => getenv('RASTREIO_PROVIDER') ?: 'demo',
    'linketrack_user'   => getenv('LINKETRACK_USER')   ?: 'teste',
    'linketrack_token'  => getenv('LINKETRACK_TOKEN')  ?: '1abcd00b2731640e886fb41a8a9671ad1434c599dbaa0a0de9a5aa619f29a83f',
    'linketrack_base'   => getenv('LINKETRACK_BASE')   ?: 'https://api.linketrack.com',

    // Senha do painel de despacho (admin_despachar.php)
    'admin_token' => getenv('OLFY_ADMIN') ?: 'troque-esta-senha',
];

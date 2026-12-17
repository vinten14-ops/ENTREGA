# Motoboy Entregas

Projeto Android inicial (Kotlin) para organizar entregas de pizzaria e iFood.

## Como gerar o APK pelo GitHub

1. Crie um repositório novo no GitHub.
2. Envie **todos os arquivos e pastas** deste projeto para a raiz do repositório.
3. Abra a aba **Actions**.
4. Se necessário, habilite GitHub Actions para o repositório.
5. Execute **Build Android APK** em Run workflow, ou faça um push na branch `main`/`master`.
6. Quando terminar, abra a execução concluída e baixe o artefato `Motoboy-Entregas-debug`.
7. Extraia o ZIP do artefato e instale `app-debug.apk` no Android.

## O que esta primeira versão já faz

- Cadastro local de pedidos (SQLite), persistente após fechar o app.
- Tipo Pizzaria ou iFood.
- Para iFood, exige localizador de 8 dígitos no cadastro; o código de segurança será digitado diretamente no site oficial.
- O código de segurança é validado e descartado; não é gravado no banco.
- Endereço, valor e indicador de bebida.
- Lista de pendentes, histórico e concluir entrega.
- Reordenação manual com setas para cima/baixo.
- Copiar localizador e abrir o site de confirmação do iFood.
- Abrir endereço/rota no Google Maps.
- Solicitação de permissão de localização.

## Limitações conhecidas desta primeira entrega

- O preenchimento automático do localizador dentro do site do iFood ainda não foi implementado. O app copia o localizador e abre o site; o preenchimento depende de o site oferecer uma interface compatível.
- O código de segurança não é solicitado nem armazenado pelo app. Digite-o diretamente no fluxo oficial do iFood no momento da confirmação.
- A rota enviada ao Google Maps usa a ordem atual dos pedidos. Ainda não há otimização automática por ruas nem mini mapa embutido no app.
- A localização usa a última posição conhecida do Android; a próxima etapa é adicionar atualização GPS ativa e otimização de rota.
- O mapa interno e o recálculo geográfico serão implementados na próxima etapa.
- A rota do Google Maps é aberta externamente; o app não controla a navegação.

## Segurança e privacidade

Não informe senha do iFood no aplicativo. A confirmação deve ocorrer no site oficial. O código de segurança do cliente não é armazenado.

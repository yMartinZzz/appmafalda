# APK com a família já cadastrada

O caminho normal é cadastrar as pessoas no próprio tablet. Se preferir que o app já abra com elas, crie a pasta `app/src/main/assets/privado/` (o git a ignora) com as fotos, as gravações e um `familia.json`:

```json
{
  "nome": "Maria",
  "pessoas": [
    {
      "id": "joao",
      "nome": "João",
      "nomeCompleto": "João Exemplo da Silva",
      "parentesco": "neto",
      "dica": "É seu neto mais velho.",
      "foto": "joao.jpg",
      "gravacao": "joao.m4a"
    }
  ]
}
```

Só `id` e `nome` são obrigatórios. O `familia.json` é lido apenas na primeira abertura; depois disso valem os cadastros do tablet.

## Frases escritas pela família

História de vida, costumes e fé rendem as melhores frases, mas são pessoais demais para um repositório público. Escreva-as em `app/src/main/assets/privado/frases.json`:

```json
{
  "modulos": [
    {
      "id": "historia",
      "titulo": "Minha história",
      "figura": "ui_fazenda",
      "depoisDe": "gente",
      "licoes": [
        {
          "titulo": "Quem eu sou",
          "figura": "ui_oi",
          "frases": [
            {
              "id": "me-chamo",
              "texto": "Eu me chamo Maria",
              "figura": "ui_oi",
              "situacao": "Alguém quer saber o seu nome. O que você responde?",
              "lacuna": "chamo",
              "errada": ["planto", "cozinho"],
              "outrasOrdens": []
            }
          ]
        },
        {
          "titulo": "Uma conversa",
          "figura": "ui_conversa",
          "conversas": [
            {"id": "vai-a-feira", "pergunta": "Você vai à feira?", "resposta": "Vou, sim.", "erradas": ["Na panela.", "É azul."]}
          ]
        },
        {
          "titulo": "Uma cantiga",
          "figura": "ui_conversa",
          "falarJunto": ["primeiro verso", "segundo verso", "terceiro verso", "quarto verso"]
        }
      ]
    }
  ]
}
```

- `depoisDe` é o `id` do módulo que vem antes (veja `Trilha.kt`); sem ele, o módulo vai para o fim.
- Cada lição usa **um** dos três: `frases` (3 por lição), `conversas` (3) ou `falarJunto` (4 versos ou mais).
- `figura` é o nome de um arquivo de `assets/figuras`, sem `.webp`.
- A `situacao` não pode conter a `lacuna`, e a frase deve virar de 3 a 5 peças. `gradle :app:testDebugUnitTest` confere isso e avisa o que corrigir.
- Um módulo com quatro ou mais `frases` também vira assunto do **Caça-palavras**: a palavra escondida é a `lacuna` (só letras, de 3 a 8).
- Este arquivo é lido a cada abertura: para mudar as frases, basta instalar um APK novo por cima.
- Guarde uma cópia fora do projeto, junto com a chave de assinatura: o git não a guarda.

Um APK assim contém dados pessoais: envie só para a família e não o publique.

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

Só `id` e `nome` são obrigatórios. O arquivo é lido apenas na primeira abertura; depois disso valem os cadastros do tablet.

Um APK assim contém dados pessoais: envie só para a família e não o publique.

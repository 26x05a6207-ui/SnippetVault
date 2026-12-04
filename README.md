# Snippet Vault - Developer Code Snippet Management System

A Java (Swing) desktop app to store, tag, search and reuse code snippets.
Project #11, Java Programming Projects - NRCM (PBL Internal Review-2).

## Features
- Add, edit, delete snippets (title, language, tags, description, code)
- Search with an inverted index (prefix + multi-word AND search)
- Filter by language and tags
- Input validation with alert dialog
- Copy code to clipboard (counts as a usage; frequently used snippets rank first)
- Persistent file storage (`data/snippets.db`) and activity log (`data/vault.log`)

## Folder structure
```
SnippetVault/
├── src/
│   ├── Snippet.java          # model
│   ├── SearchIndex.java      # inverted index + search algorithm
│   ├── SnippetStore.java     # storage, search, logging
│   └── SnippetVaultApp.java  # Swing GUI
├── README.md
└── .gitignore
```

## Algorithm (search)
1. Tokenize title, language, tags, description and code into lowercase tokens.
2. Build an inverted index: `token -> set of snippet ids` (TreeMap keeps tokens sorted).
3. For each query word, range-scan the TreeMap for tokens with that prefix and union their id sets.
4. Intersect the sets of all query words (AND).
5. Apply language and tag filters, sort by usage count (desc) then title.

## Build and run (JDK 8+)
```
javac -d out src/*.java
java -cp out SnippetVaultApp
```
The `data/` folder is created in the directory you run from, with 3 sample snippets on first launch.

## Sample test cases
| Input | Expected |
|---|---|
| Search `bin` | Binary Search |
| Search `join`, language SQL | Select with JOIN |
| Tags `string` | Reverse a String |
| Search `zzz` | 0 results |
| Save with empty title | "Invalid input" alert |

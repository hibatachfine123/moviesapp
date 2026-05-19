# 🎬 MoviesApp

Application Android de découverte de films et séries, développée en Java avec Android Studio.

## 📱 Fonctionnalités

- 🔐 **Authentification** via Firebase Auth
- 🎬 **Catalogue de films et séries** via l'API TMDB
- 🤖 **CineBot AI** — Chatbot intelligent propulsé par Groq AI
- 🗺️ **Carte des cinémas** via Google Maps

## 🛠️ Technologies utilisées

| Côté | Technologies |
|------|-------------|
| Frontend | Java, Android Studio |
| Backend | Firebase (Auth, Firestore, Storage) |
| APIs | TMDB API, Groq AI |
| Autres | Google Maps, Retrofit, Glide, Room |

## 📁 Contenu du dépôt

| Fichier | Description |
|--------|-------------|
| `app/` | Code source Android |
| `backend/` | Repo backend (submodule Firebase) |
| `presentation.pptx` | Présentation du projet |
| `rapport.pdf` | Rapport du projet |
| `video.mp4` | Démonstration de l'application |

## ⚙️ Installation

1. Cloner le repo :
```bash
   git clone --recurse-submodules https://github.com/hibatachfine123/moviesapp.git
```
2. Ouvrir le projet dans **Android Studio**
3. Ajouter votre clé API dans `local.properties` :
GROQ_API_KEY=votre_clé_ici
4. Lancer l'application sur un émulateur ou appareil Android

## 👩‍💻 Développé par

**Hiba Tachfine** — Projet Android Studio
Ajout du README

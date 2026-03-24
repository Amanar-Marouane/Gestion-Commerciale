# Gestion Commerciale - Microservices Docker

## Architecture

```
                        ┌─────────────────┐
                        │  Eureka Server  │
                        │   :8761         │
                        └────────┬────────┘
                                 │ discovery
                        ┌────────┴────────┐
                        │  Config Server  │
                        │   :9999         │
                        └────────┬────────┘
                                 │ config
              ┌──────────────────┼──────────────────┐
              │                  │                  │
     ┌────────┴───────┐ ┌────────┴───────┐ ┌────────┴───────┐
     │ client-service │ │invoice-service │ │product-service │
     │   :9095        │ │   :8082        │ │   :8083        │
     └────────┬───────┘ └────────┬───────┘ └────────┬───────┘
              │                  │                  │
         ┌────┴────┐        ┌────┴────┐        ┌────┴────┐
         │client-db│        │invoice-db│        │product-db│
         │postgres │        │ mysql   │        │ mysql   │
         │ :5432   │        │ :13307  │        │ :13308  │
         └─────────┘        └─────────┘        └─────────┘
              │                  │                  │
              └──────────────────┼──────────────────┘
                        ┌────────┴────────┐
                        │ Gateway Service │
                        │   :8888         │
                        └─────────────────┘
```

## Prérequis

- Docker Desktop installé et démarré
- Ports disponibles : 8761, 9999, 8888, 8082, 8083, 9095, 5432, 13307, 13308

---

## Variables d'environnement

Chaque service reçoit ses variables via le `docker-compose.yml` qui overrident les valeurs locales.

### eureka-server
| Variable | Valeur | Description |
|---|---|---|
| _(aucune)_ | | Standalone, pas de variables nécessaires |

### config-server
| Variable | Valeur | Description |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `native` | Lit les configs depuis le volume local |
| `SPRING_CLOUD_CONFIG_SERVER_NATIVE_SEARCHLOCATIONS` | `file:/config-repo` | Chemin des fichiers de config |

### invoice-service
| Variable | Valeur | Description |
|---|---|---|
| `CONFIG_SERVER_URI` | `http://config-server:9999` | Adresse du config server |
| `EUREKA_URI` | `http://eureka-server:8761/eureka/` | Adresse Eureka |
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://invoice-db:3306/facturationdb` | BDD MySQL |
| `SPRING_DATASOURCE_USERNAME` | `root` | Utilisateur BDD |
| `SPRING_DATASOURCE_PASSWORD` | `heiji123` | Mot de passe BDD |
| `SERVICES_CLIENT_URL` | `http://client-service:9095` | URL Feign → client-service |
| `SERVICES_PRODUCT_URL` | `http://product-service:8083` | URL Feign → product-service |

### product-service
| Variable | Valeur | Description |
|---|---|---|
| `CONFIG_SERVER_URI` | `http://config-server:9999` | Adresse du config server |
| `EUREKA_URI` | `http://eureka-server:8761/eureka/` | Adresse Eureka |
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://product-db:3306/produitdb` | BDD MySQL |
| `SPRING_DATASOURCE_USERNAME` | `root` | Utilisateur BDD |
| `SPRING_DATASOURCE_PASSWORD` | `heiji123` | Mot de passe BDD |

### client-service
| Variable | Valeur | Description |
|---|---|---|
| `CONFIG_SERVER_URI` | `http://config-server:9999` | Adresse du config server |
| `EUREKA_URI` | `http://eureka-server:8761/eureka/` | Adresse Eureka |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://client-db:5432/clientdb` | BDD PostgreSQL |
| `SPRING_DATASOURCE_USERNAME` | `postgres` | Utilisateur BDD |
| `SPRING_DATASOURCE_PASSWORD` | `heiji123` | Mot de passe BDD |
| `SERVER_PORT` | `9095` | Port du service |

### gateway-service
| Variable | Valeur | Description |
|---|---|---|
| `CONFIG_SERVER_URI` | `http://config-server:9999` | Adresse du config server |
| `EUREKA_URI` | `http://eureka-server:8761/eureka/` | Adresse Eureka |

---

## Lancer la stack

```bash
# 1. Cloner le projet
git clone <repo-url>
cd Gestion-Commerciale

# 2. Lancer tous les conteneurs
docker-compose up -d --build

# 3. Suivre les logs
docker-compose logs -f

# 4. Vérifier que tout est UP
docker-compose ps
```

## Arrêter la stack

```bash
# Arrêter sans supprimer les données
docker-compose down

# Arrêter ET supprimer les volumes (reset BDD)
docker-compose down -v
```

---

## Vérification

| URL | Description |
|---|---|
| http://localhost:8761 | Eureka Dashboard — voir les services enregistrés |
| http://localhost:9999/actuator/health | Config Server health |
| http://localhost:9999/invoice-service/default | Config de invoice-service |
| http://localhost:9999/client-service/default | Config de client-service |
| http://localhost:9999/product-service/default | Config de product-service |

---

## Tester avec Postman

1. Importer `postman/Gestion-Commerciale-Services.postman_collection.json`
2. Importer `postman/Gestion-Commerciale-Docker.postman_environment.json`
3. Sélectionner l'environnement **"Gestion Commerciale - Docker (Gateway)"**
4. Exécuter dans l'ordre :

| Ordre | Request | Résultat |
|---|---|---|
| 1 | `Create Client` | 201 → `client_id` sauvegardé auto |
| 2 | `Create Product` | 201 → `product_id` sauvegardé auto |
| 3 | `Create Invoice` | 201 → facture créée avec client + produit |
| 4 | `Get All Invoices` | liste toutes les factures |

---

## Endpoints disponibles (via Gateway :8888)

### Client Service
| Méthode | URL | Description |
|---|---|---|
| `GET` | `/api/clients` | Lister tous les clients |
| `GET` | `/api/clients/{id}` | Récupérer un client |
| `POST` | `/api/clients` | Créer un client |
| `DELETE` | `/api/clients/{id}` | Supprimer un client |

### Product Service
| Méthode | URL | Description |
|---|---|---|
| `GET` | `/api/produits` | Lister tous les produits |
| `GET` | `/api/produits/{id}` | Récupérer un produit |
| `POST` | `/api/produits` | Créer un produit |
| `PATCH` | `/api/produits/{id}/decrement?quantity=N` | Décrémenter le stock |

### Invoice Service
| Méthode | URL | Description |
|---|---|---|
| `GET` | `/api/factures` | Lister toutes les factures |
| `GET` | `/api/factures/{id}` | Récupérer une facture |
| `POST` | `/api/factures` | Créer une facture |

---

## Exemples de requêtes

```bash
# Créer un client
curl -X POST http://localhost:8888/api/clients \
  -H "Content-Type: application/json" \
  -d '{"nom":"Dupont","prenom":"Marie","email":"marie@test.com","telephone":"0611223344"}'

# Créer un produit
curl -X POST http://localhost:8888/api/produits \
  -H "Content-Type: application/json" \
  -d '{"title":"Laptop","price":999.99,"quantity":10}'

# Créer une facture
curl -X POST http://localhost:8888/api/factures \
  -H "Content-Type: application/json" \
  -d '{"customerId":1,"items":[{"productId":1,"quantity":2}]}'
```

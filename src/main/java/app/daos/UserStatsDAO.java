package app.daos;

import app.entities.enums.Result;
import app.entities.UserStats;
import app.exceptions.ApiException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.TypedQuery;

import java.util.List;

public class UserStatsDAO {

    private EntityManagerFactory emf;

    public UserStatsDAO(EntityManagerFactory emf) {
        this.emf = emf;
    }

    public UserStats getById(Integer id) {
        if (id == null) {
            throw new ApiException(400, "UserID is required");
        }
        try (EntityManager em = emf.createEntityManager()) {
            try {
                UserStats userStats = em.find(UserStats.class, id);
                if (userStats != null) {
                    return userStats;
                }
                throw ApiException.notFound("User-stats", id);
            } catch (PersistenceException e) {
                throw new ApiException(500, "Get user stats failed: " + e.getMessage());
            }
        }
    }

    public List<UserStats> getAll() {
        try (EntityManager em = emf.createEntityManager()) {
            try {
                TypedQuery<UserStats> query = em.createQuery("SELECT us FROM UserStats us", UserStats.class);
                return query.getResultList();
            } catch (PersistenceException e) {
                throw new ApiException(500, "Get all users stats failed: " + e.getMessage());
            }
        }
    }

    // records a finished game between two users in ONE transaction:
    // both new ratings are calculated from the OLD ratings, and both players are saved together or not at all
    public void recordGameResult(Integer whiteUserId, Integer blackUserId, Result whiteResult) {
        if (whiteUserId == null || blackUserId == null) {
            throw new ApiException(400, "Both user ids are required");
        }
        if (whiteUserId.equals(blackUserId)) {
            throw new ApiException(400, "A user cannot play against themselves");
        }
        if (whiteResult == null) {
            throw new ApiException(400, "Result is required");
        }
        Result blackResult = switch (whiteResult) {
            case WIN -> Result.LOSS;
            case LOSS -> Result.WIN;
            case DRAW -> Result.DRAW;
        };

        try (EntityManager em = emf.createEntityManager()) {
            em.getTransaction().begin();
            try {
                UserStats white = em.find(UserStats.class, whiteUserId);
                if (white == null) {
                    throw ApiException.notFound("User-stats", whiteUserId);
                }
                UserStats black = em.find(UserStats.class, blackUserId);
                if (black == null) {
                    throw ApiException.notFound("User-stats", blackUserId);
                }

                // read both ratings BEFORE changing either
                double whiteOldMmr = white.getMmr();
                double blackOldMmr = black.getMmr();
                white.recordRatedResult(whiteResult, blackOldMmr);
                black.recordRatedResult(blackResult, whiteOldMmr);

                em.getTransaction().commit();
            } catch (PersistenceException e) {
                if (em.getTransaction().isActive()) {
                    em.getTransaction().rollback();
                }
                throw new ApiException(500, "Recording game result failed: " + e.getMessage());
            } catch (RuntimeException e) {
                if (em.getTransaction().isActive()) {
                    em.getTransaction().rollback();
                }
                throw e;
            }
        }
    }

    //skal måske refactores pga mmr, da det kræver begge spillerens nuværende mmr for at beregne det nye
    public UserStats recordResult(Integer id, Result result) {
        if (id == null) {
            throw new ApiException(400, "Provided userId is null");
        }
        if (result == null) {
            throw new NullPointerException("Provided result is null");
        }
        UserStats userStats;
        try (EntityManager em = emf.createEntityManager()) {
            em.getTransaction().begin();
            try {
                userStats = em.find(UserStats.class, id);
                if (userStats == null) {
                    throw ApiException.notFound("User-stats", id);
                }
                userStats.recordResult(result);
                em.getTransaction().commit();
            } catch (PersistenceException e) {
                if (em.getTransaction().isActive()) {
                    em.getTransaction().rollback();
                }
                throw new ApiException(500, "Recording result failed: " + e.getMessage());
            } catch (RuntimeException e) {
                if (em.getTransaction().isActive()) {
                    em.getTransaction().rollback();
                }
                throw e;
            }
        }
        return userStats;
    }


}

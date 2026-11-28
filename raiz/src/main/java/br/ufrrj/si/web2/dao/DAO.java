package br.ufrrj.si.web2.dao;

import java.lang.reflect.ParameterizedType;
import java.util.List;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.NoResultException;
import jakarta.persistence.NonUniqueResultException;
import jakarta.persistence.Persistence;
import jakarta.persistence.Query;

public class DAO<T> implements DAOInterface<T> {

    private static EntityManagerFactory factory;
    protected EntityManager manager;

    public DAO() {
        open();
    }

    public void open() {
        if (factory == null || !factory.isOpen()) {
            factory = Persistence.createEntityManagerFactory("sgha");
        }
        if (manager == null || !manager.isOpen()) {
            manager = factory.createEntityManager();
        }
    }

    public void close() {
        if (manager != null && manager.isOpen()) {
            manager.close();
        }
        manager = null;
    }

    protected EntityManager getManager() {
        if (manager == null || !manager.isOpen()) {
            open();
        }
        return manager;
    }

    @Override
    public void persist(T obj) {
        getManager().persist(obj);
    }

    @Override
    public void remove(T obj) {
        EntityManager em = getManager();
        if (!em.contains(obj)) {
            obj = em.merge(obj);
        }
        em.remove(obj);
    }

    @Override
    public T merge(T obj) {
        return getManager().merge(obj);
    }

    @Override
    public void refresh(T obj) {
        getManager().refresh(obj);
    }

    @SuppressWarnings("unchecked")
    public T find(Object chave) {
        Class<T> type = (Class<T>) ((ParameterizedType) this.getClass()
                .getGenericSuperclass()).getActualTypeArguments()[0];
        return getManager().find(type, chave);
    }

    @SuppressWarnings("unchecked")
    public List<T> findAll() {
        Class<T> type = (Class<T>) ((ParameterizedType) this.getClass()
                .getGenericSuperclass()).getActualTypeArguments()[0];
        Query query = getManager().createQuery("select x from " + type.getSimpleName() + " x");
        return (List<T>) query.getResultList();
    }

    @SuppressWarnings("unchecked")
    protected List<T> findByField(String campo, String valor) {
        Class<T> type = (Class<T>) ((ParameterizedType) this.getClass()
                .getGenericSuperclass()).getActualTypeArguments()[0];
        Query query = getManager().createQuery(
                "select x from " + type.getSimpleName() + " x where x." + campo + " = :valor");
        query.setParameter("valor", valor);
        return (List<T>) query.getResultList();
    }

    // ----------------------------------------------------------
    // ----------------------- TRANSAÇÃO ------------------------
    // ----------------------------------------------------------

    public void begin() {
        if (!getManager().getTransaction().isActive()) {
            getManager().getTransaction().begin();
        }
    }

    public void commit() {
        if (getManager().getTransaction().isActive()) {
            getManager().getTransaction().commit();
            getManager().clear();
        }
    }

    public void flush() {
        getManager().flush();
    }

    public void rollback() {
        if (getManager().getTransaction().isActive()) {
            getManager().getTransaction().rollback();
        }
    }

    // ----------------------------------------------------------
    // ----------------------- USO DE JPQL ----------------------
    // ----------------------------------------------------------

    public Object findByQuery(String consultaJPQL) {
        try {
            Query q = getManager().createQuery(consultaJPQL);
            return q.getSingleResult();
        } catch (NoResultException | NonUniqueResultException e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    public List<T> findAllByQuery(String consulta) {
        try {
            Query q = getManager().createQuery(consulta);
            return q.getResultList();
        } catch (NoResultException | NonUniqueResultException e) {
            return null;
        }
    }

    public int executeUpdate(String consulta) {
        Query q = getManager().createQuery(consulta);
        return q.executeUpdate();
    }
}

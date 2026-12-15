
package com.inspoworks.ats.api;

import java.lang.reflect.Field;
import java.util.List;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.CriteriaUpdate;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

public class PostgreTemplate<T> {

	private EntityManager entityManager;
	private Class<T> entityClass;
	private CriteriaBuilder crBuilder;
	private CriteriaQuery<T> crQuery;
	private Root<T> root;
	
	public PostgreTemplate(EntityManager manager , Class<T> entity) {
		entityClass = entity;
		entityManager = manager;
		crBuilder = entityManager.getCriteriaBuilder();
		crQuery = crBuilder.createQuery(entityClass);
		root = crQuery.from(entityClass);
		crQuery.select(root);
	}
	
	private List<T> getResults( ){
		return entityManager.createQuery(crQuery).getResultList();
	}
	
	private T getSingeleResults( ){
		return entityManager.createQuery(crQuery).getSingleResult();
	}
 	
	public List<T> findAll(){ 		 
		return entityManager.createQuery(crQuery).getResultList();
	}
	
	public T createNativeQuery(String query) {
		return  entityManager.createQuery(query,entityClass).getSingleResult();
	}
	
	public List<T> createNativeQueries(String query) {
		return  entityManager.createQuery(query,entityClass).getResultList();
	}
	
	public List<T> findByEqaulsPropertyName(String propertyName , String value){
		 crQuery.where(equalPredicate(propertyName, value));
		return getResults();
	}
	
	public List<T> findByContainsPropertyName(String propertyName , String value){
		 crQuery.where(containsPredicate(propertyName, value));
		return getResults();
	} 
	 
	public <valueList> List<T> findByPropertyNameIn(String propertyName , List<valueList> values){ 
		crQuery.where(InPredicate(propertyName, values));
		return getResults();	
	}
	
	public void setDistinct(boolean distinct) {
		crQuery.distinct(distinct);
	}
	
	public List<T> findByAndConditions(List<Predicate> data){
		Predicate finalPredicate = crBuilder.and(data.toArray(new Predicate[0])) ; 
		crQuery.where(finalPredicate);
		return getResults();
	}
	
	public T findSingleResult(List<Predicate> data, ConditionTypes type){
		Predicate finalPredicate = null;
		if(type.equals("AND")) {
			finalPredicate = crBuilder.and(data.toArray(new Predicate[0])); 
		}
		else if(type.equals("OR")) {
			finalPredicate = crBuilder.or(data.toArray(new Predicate[0])) ; 
		}  
		crQuery.where(finalPredicate);
		return getSingeleResults();
	}
	
	public List<T> getTypedQuery(String query , String key , String value){
		TypedQuery<T> Tquery = entityManager.createQuery(query , entityClass);
		Tquery.setParameter(key, value);
		
		return Tquery.getResultList();
	}
 
	
	public <updateType extends List<Predicate> & Predicate> int updateData(updateType predicates){
		int result = 0;
 		CriteriaUpdate<T> criteriaUpdate = crBuilder.createCriteriaUpdate(entityClass);
		criteriaUpdate.from(entityClass);
		
		System.err.println(predicates instanceof List<?>);
		System.err.println(predicates instanceof Predicate);
		
		if(predicates instanceof List<?>){
			
		}
		else if(predicates instanceof Predicate) {
			
		} 
		result = entityManager.createQuery(criteriaUpdate).executeUpdate();
		return result;
	}
	
	
	public List<T> findByMultipleOrConditons(List<Predicate> predicates){
		Predicate orPredicate = crBuilder.or(predicates.toArray(new Predicate[0]));
		crQuery.where(orPredicate);
		return getResults();
	}
	
	public List<T> findByMultipleAndConditons(List<Predicate> predicates){
		Predicate orPredicate = crBuilder.and(predicates.toArray(new Predicate[0]));
		crQuery.where(orPredicate); 
		return getResults();
	}
	
	
	public int updateValue(List<Field> propertiesName , T object) {
		return 0;
	}
	 
	
	// PREDICATES  
	// to Create Conditions
	public Predicate equalPredicate(String propertyName, String value) { 
		return crBuilder.equal(root.get(propertyName),value);
	}
	
	public Predicate lessThanPredicate(String propertyName , Integer value) {
		return crBuilder.lt(root.get(propertyName), value);
	}
	
	public Predicate greaterThanPredicate(String propertyName , Integer value) {
		return crBuilder.gt(root.get(propertyName), value);
	}
	
	public Predicate betweenPredicate(String propertyName , Integer start , Integer end) {
		return crBuilder.between(root.get(propertyName), start , end);
	}
	
	public Predicate containsPredicate(String propertyName , String value) { 
		return crBuilder.like(root.get(propertyName), "%"+ value + "%");
	}
	
	public Predicate InPredicate(String propertyName , List<?> value) { 
		return root.get(propertyName).in(value);
	}
 

	
}




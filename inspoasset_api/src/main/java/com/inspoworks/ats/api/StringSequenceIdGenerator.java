package com.inspoworks.ats.api;

import java.io.Serializable;
import java.util.Properties;

import org.hibernate.HibernateException;
import org.hibernate.MappingException;
import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.id.enhanced.SequenceStyleGenerator;
import org.hibernate.internal.util.config.ConfigurationHelper;
import org.hibernate.metamodel.spi.MappingMetamodelImplementor;
import org.hibernate.service.ServiceRegistry;
import org.hibernate.type.StandardBasicTypes;
import org.hibernate.type.Type;

public class StringSequenceIdGenerator extends SequenceStyleGenerator {

	private static final long serialVersionUID = 1L;
	public static final String VALUE_PREFIX_PARAM = "valuePrefix";
	public static final String VALUE_PREFIX_DEFAULT = "";
	public static final String INCREMENT_PARAM = "increment_size";
	private String valuePrefix;
	public static final String NUMBER_FORMAT_PARAM = "numberFormat";
	public static final String NUMBER_FORMAT_DEFAULT = "";
	private String numberFormat;

	@Override
	public Serializable generate(SharedSessionContractImplementor session, Object object) throws HibernateException {
		Object generated = super.generate(session, object);
		// Convert Long to String with prefix and formatting
		if (generated instanceof Long) {
			return valuePrefix + String.format(numberFormat, generated);
		}
		// Fallback for other numeric types - cast to Number
		if (generated instanceof Number) {
			return valuePrefix + String.format(numberFormat, ((Number) generated).longValue());
		}
		// Final fallback
		return valuePrefix + String.format(numberFormat, generated);
	}

	@Override
	public void configure(Type type, Properties params, ServiceRegistry serviceRegistry) throws MappingException {
		// For Hibernate 6.x, we need to configure the generator to use Long internally
		// The sequence will generate Long values, which we then convert to String
		// Try to get TypeConfiguration through reflection on the Type parameter
		org.hibernate.type.spi.TypeConfiguration typeConfiguration = null;
		
		try {
			// Try to access TypeConfiguration through the Type's session factory
			java.lang.reflect.Method getSessionFactoryMethod = type.getClass().getMethod("getSessionFactory");
			Object sfObj = getSessionFactoryMethod.invoke(type);
			if (sfObj instanceof SessionFactoryImplementor) {
				SessionFactoryImplementor sfi = (SessionFactoryImplementor) sfObj;
				MappingMetamodelImplementor mappingMetamodel = sfi.getRuntimeMetamodels().getMappingMetamodel();
				typeConfiguration = mappingMetamodel.getTypeConfiguration();
			}
		} catch (Exception e) {
			// Try alternative: direct method on Type
			try {
				java.lang.reflect.Method method = type.getClass().getMethod("getTypeConfiguration");
				Object result = method.invoke(type);
				if (result instanceof org.hibernate.type.spi.TypeConfiguration) {
					typeConfiguration = (org.hibernate.type.spi.TypeConfiguration) result;
				}
			} catch (Exception e2) {
				// Continue to fallback
			}
		}
		
		// If we found TypeConfiguration, use it to resolve Long type
		if (typeConfiguration != null) {
			try {
				Type longType = typeConfiguration.getBasicTypeRegistry().resolve(StandardBasicTypes.LONG);
				super.configure(longType, params, serviceRegistry);
				valuePrefix = ConfigurationHelper.getString(VALUE_PREFIX_PARAM, params, VALUE_PREFIX_DEFAULT);
				numberFormat = ConfigurationHelper.getString(NUMBER_FORMAT_PARAM, params, NUMBER_FORMAT_DEFAULT);
				return;
			} catch (Exception e) {
				// Fall through to fallback
			}
		}
		
		// Fallback: This will likely cause the original error, but we need to try
		// The application may need to be updated to use a different ID generation strategy
		// or the Hibernate version may need adjustment
		super.configure(type, params, serviceRegistry);
		valuePrefix = ConfigurationHelper.getString(VALUE_PREFIX_PARAM, params, VALUE_PREFIX_DEFAULT);
		numberFormat = ConfigurationHelper.getString(NUMBER_FORMAT_PARAM, params, NUMBER_FORMAT_DEFAULT);
	}

}
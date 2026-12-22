// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.spring.cloud.autoconfigure.implementation.jdbc;

public final class JdbcPropertyConstants {

    private JdbcPropertyConstants() {
    }

    public static final String POSTGRES_DRIVER_CLASS_NAME = "org.postgresql.Driver";
    public static final String POSTGRES_AUTH_PLUGIN_CLASS_NAME = "com.azure.identity.extensions.jdbc.postgresql.AzurePostgresqlAuthenticationPlugin";
    public static final String POSTGRES_AUTH_PLUGIN_INTERFACE_CLASS_NAME = "org.postgresql.plugin.AuthenticationPlugin";
    public static final String POSTGRESQL_PROPERTY_NAME_AUTHENTICATION_PLUGIN_CLASSNAME = "authenticationPluginClassName";
    public static final String POSTGRESQL_PROPERTY_NAME_SSL_MODE = "sslmode";
    public static final String POSTGRESQL_PROPERTY_VALUE_SSL_MODE = "verify-full";
    public static final String POSTGRESQL_PROPERTY_NAME_SSL_FACTORY = "sslfactory";
    public static final String POSTGRESQL_PROPERTY_VALUE_SSL_FACTORY = "org.postgresql.ssl.DefaultJavaSSLFactory";
    public static final String POSTGRESQL_PROPERTY_NAME_SSL_ROOT_CERT = "sslrootcert";
    public static final String POSTGRESQL_PROPERTY_NAME_APPLICATION_NAME = "ApplicationName";
    public static final String POSTGRESQL_PROPERTY_NAME_ASSUME_MIN_SERVER_VERSION = "assumeMinServerVersion";
    public static final String POSTGRESQL_PROPERTY_VALUE_ASSUME_MIN_SERVER_VERSION = "9.0.0";

    public static final String MYSQL_DRIVER_CLASS_NAME = "com.mysql.cj.jdbc.Driver";
    public static final String MYSQL_AUTH_PLUGIN_CLASS_NAME = "com.azure.identity.extensions.jdbc.mysql.AzureMysqlAuthenticationPlugin";
    public static final String MYSQL_AUTH_PLUGIN_INTERFACE_CLASS_NAME = "com.mysql.cj.protocol.AuthenticationPlugin";

    public static final String MYSQL_PROPERTY_NAME_CONNECTION_ATTRIBUTES = "connectionAttributes";
    public static final String MYSQL_PROPERTY_CONNECTION_ATTRIBUTES_ATTRIBUTE_EXTENSION_VERSION = "_extension_version";
    public static final String MYSQL_PROPERTY_CONNECTION_ATTRIBUTES_DELIMITER = ",";
    public static final String MYSQL_PROPERTY_CONNECTION_ATTRIBUTES_KV_DELIMITER = ":";
    public static final String MYSQL_PROPERTY_NAME_SSL_MODE = "sslMode";
    public static final String MYSQL_PROPERTY_VALUE_SSL_MODE = "VERIFY_IDENTITY";
    public static final String MYSQL_PROPERTY_NAME_USE_SSL = "useSSL";
    public static final String MYSQL_PROPERTY_VALUE_USE_SSL = "true";
    public static final String MYSQL_PROPERTY_NAME_DEFAULT_AUTHENTICATION_PLUGIN = "defaultAuthenticationPlugin";
    public static final String MYSQL_PROPERTY_NAME_AUTHENTICATION_PLUGINS = "authenticationPlugins";

}

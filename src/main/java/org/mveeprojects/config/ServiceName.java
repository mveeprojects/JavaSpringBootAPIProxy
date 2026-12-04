package org.mveeprojects.config;

/**
 * The downstream REST APIs queried for a customer:
 * <ul>
 *   <li>{@code INFO} — customer account information (name, contact details)</li>
 *   <li>{@code HISTORY} — history of books borrowed by the customer</li>
 * </ul>
 */
public enum ServiceName {
    INFO, HISTORY
}

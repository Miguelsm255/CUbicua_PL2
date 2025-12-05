package Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Calendar;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;
import logic.Log;


/**
 * Clase encargada de gestionar la conexión con la base de datos
 */
public class ConectionDDBB {

	/**
	 * Obtiene una conexión con la base de datos
	 * @param autoCommit
	 * Indica si la conexión debe hacer commit automáticamente
	 * @return
	 * Conexión con la base de datos
	 * @throws NullPointerException
	 * Si no se puede obtener la conexión
	 */
	public Connection obtainConnection(boolean autoCommit) throws NullPointerException {
        Connection con=null;
        int intentos = 5;
        for (int i = 0; i < intentos; i++) {
        	Log.log.info("Attempt " + i + " to connect to the database");
        	try {
                Context ctx = new InitialContext();
                DataSource ds = (DataSource) ctx.lookup("java:/comp/env/jdbc/ubicua");
	            con = ds.getConnection();
                Calendar calendar = Calendar.getInstance();
                java.sql.Date date = new java.sql.Date(calendar.getTime().getTime());
	            Log.log.debug("Connection creation. Bd connection identifier: " + con.toString() + " obtained in " + date.toString());
	            con.setAutoCommit(autoCommit);
	          	Log.log.info("Conection obtained in the attempt: " + i);
	            i = intentos;

	        } catch (NamingException ex) {
	            Log.log.error("Error getting connection while trying: " + i + " = " + ex); 
	        } catch (SQLException ex) {
	            Log.log.error("ERROR sql getting connection while trying: " + i + " = " + ex.getSQLState() + "\n" + ex.toString());
	            throw (new NullPointerException("SQL connection is null"));
	        }
		}      
        return con;
    }
    
    /**
     * Cierra la transacción actual
     * @param con
     * Conexión con la base de datos
     */
    public void closeTransaction(Connection con) {
        try {
            con.commit();
            Log.log.debug("Transaction closed");
        } catch (SQLException ex) {
            Log.log.error("Error closing the transaction: " + ex);
        }
    }
    
    /**
     * Cancela la transacción actual
     * @param con
     * Conexión con la base de datos
     */
    public void cancelTransaction(Connection con) {
        try {
            con.rollback();
            Log.log.debug("Transaction canceled");
        } catch (SQLException ex) {
            Log.log.error("ERROR sql when canceling the transation: " + ex.getSQLState() + "\n"  + ex.toString());
        }
    }

    /**
     * Cierra la conexión con la base de datos
     * @param con
     * Conexión con la base de datos
     */
    public void closeConnection(Connection con) {
        try {
        	Log.log.info("Closing the connection");
            if (null != con) {
				Calendar calendar = Calendar.getInstance();
				java.sql.Date date = new java.sql.Date(calendar.getTime().getTime());
	            Log.log.debug("Connection closed. Bd connection identifier: " + con.toString() + " obtained in " + date.toString());
                con.close();
            }
        	Log.log.info("The connection has been closed");

        } catch (SQLException e) {
        	Log.log.error("ERROR sql closing the connection: " + e);
        	e.printStackTrace();
        }
    }
    
    /**
     * Crea un PreparedStatement a partir de una conexión y una sentencia SQL
     * @param con
     * Conexión con la base de datos
     * @param sql
     * Sentencia SQL
     * @return
     * PreparedStatement creado
     */
    public static PreparedStatement getStatement(Connection con,String sql) {
        PreparedStatement ps = null;
        try {
            if (con != null) {
                ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            }
        } catch (SQLException ex) {
    	    Log.log.warn("ERROR sql creating PreparedStatement: " + ex.toString());
        }

        return ps;
    }    

    /**
     * Obtiene los datos de la base de datos
     * @param con
     * Conexión con la base de datos
     * @return
     * PreparedStatement con la consulta
     */
    public static PreparedStatement GetDataBD(Connection con) {
    	return getStatement(con,"SELECT * FROM UBICUA.CALLES");  	
    }
    
    /**
     * Inserta datos en la base de datos
     * @param con
     * Conexión con la base de datos
     * @return
     * PreparedStatement con la consulta
     */
    public static PreparedStatement SetDataBD(Connection con) {
    	return getStatement(con,"INSERT INTO UBICUA.CALLES VALUES (?,?)");  	
    }
}

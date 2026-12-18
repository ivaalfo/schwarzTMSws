package eus.martico.schwarz.dao.slots.external;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.PreparedStatementSetter;
import org.springframework.stereotype.Repository;

import eus.martico.schwarz.dao.BaseGenDAO;
import eus.martico.schwarz.model.dto.SlotDTO;
import eus.martico.schwarz.model.dto.SlotReqExternDTO;


/**
 * 
 * @author Martico S.L. :: ialfonso
 * @version 1.0
 * @see https://www.martico.es/
 *
 */
@Repository("externalSlotsDAO")
public class ExternalSlotsDAOImp extends BaseGenDAO<SlotDTO> implements ExternalSlotsIDAO {
	
	//Consulta para validacion previa a tsRequest
	private static final String SQL_VALIDAR_DESTINOS = 
		"SELECT count(*) " +
			"FROM lddese " +
		    "WHERE dodest = (SELECT trim(alalcl) FROM ldalma, ldalmx WHERE alalky = alxlky AND alxcmp4 = ?) || SUBSTR(?, 1, 7) " +
		    "  AND doorky = 0 " +
			"  AND dotrky = 0 " +
			"  AND doesta = '00'";
	
	
	//Consulta para la validación previa
    private static final String SQL_VALIDAR_PEDIDO_Y_RESERVA = 
    	"SELECT " +
    		"o.ocorky AS OCORKY, " +
            "SUBSTR(x.alxcmp4, 1, 4) AS ALMACEN_REAL, " +
            "COUNT(d.doorky) AS DOORKY " +
            "FROM ldorca o " +
             	"INNER JOIN ldalmx x ON x.alxlky = o.ocalky AND x.alxact = 'Y' " +
               	"LEFT JOIN lddese d ON d.doorky = o.ocorky " +
            "WHERE o.ocorde = ? " +
            "GROUP BY o.ocorky, SUBSTR(x.alxcmp4, 1, 4)";
    
    //QUERY de tsRequest para recuperar slots validos ::
    private static final String SQL_SELECT_ALL_TIME_SLOTS = 
    	"SELECT " +
    		"TRIM(substr(VARCHAR_FORMAT(TIMESTAMP(char(sufech, ISO)||'-'|| " +
    			"substr(ashors, (int(sunuho) *10)-9, 2)||'.'|| substr(ashors, " +
    			"(int(sunuho) *10)-6, 2)||'.00.000000') - CURRENT TIMEZONE, 'YYYY-MM-DD') || 'T' || " +
    			"VARCHAR_FORMAT(TIMESTAMP(char(sufech, ISO)||'-'|| substr(ashors, " +
    			"(int(sunuho) *10)-9, 2)||'.'|| substr(ashors, (int(sunuho) *10)-6, 2)||'.00.000000')" +
    			" - CURRENT TIMEZONE, 'HH24:MI:SS') || 'Z', 1, 24)) AS FECHA_HORA, " +
    		"sunudc AS DOCK " +
    	"FROM ldseus, ldalmx, ldalse " +
    	"WHERE sufech BETWEEN ? AND ? " +
    		"AND suesta = '00' " +
    		"AND sudoky = 0 " +
    		"AND suorky = 0 " +
    		"AND substr(alxcmp4, 1, 4) = ? " +
    		"AND alxlky = sualky " +
    		"AND alxact = 'Y' " +
    		"AND asasky = suasky " +
    	"ORDER BY sufech, sunudc, sunuho";
    
    
    //tsReserve : QUERY_A : para recuperar id_semana e id_almacen ::
    private static final String SQL_SELECT_FROM_LDDESE = 
        "SELECT dodoky, doalky " +
        "FROM lddese " +
        "WHERE dodest = (SELECT trim(alalcl) FROM ldalma, ldalmx WHERE alalky = alxlky AND alxcmp4 = ?) || SUBSTR(?, 1, 7) " +
        "  AND doorky = 0 " +
        "  AND dotrky = 0 " +
        "  AND doesta = '00' " +
        "FETCH FIRST ROW ONLY";

    //tsReserve : QUERY_B : Actualizar cabecera LDDESE a estado '15'
    private static final String SQL_UPDATE_LDDESE = 
        "UPDATE lddese SET " +
        "  doesta = '15', " +
        "  doorky = ?, " +
        "  dotrky = 7333, " +
        "  dofecg = ?, " +
        "  dohocg = RIGHT('00' || TRIM(CHAR(INT(SUBSTR(?, 1, 2)) + INT(CURRENT TIMEZONE / 10000))), 2) || SUBSTR(?, 3, 3), " +
        "  dodock = ?, " +
        "  domatr = 'XXX', " +
        "  doremo = 'XXX', " +
        "  dousca = 'TMS', " +
        "  dofeca = CURRENT TIMESTAMP " +
        "WHERE dodoky = ?";

    //tsReserve : QUERY_C : Buscar el hueco exacto (suusky) en LDSEUS
    private static final String SQL_SELECT_SLOT_LDSEUS = 
        "SELECT suusky " +
        "FROM ldseus " +
        "WHERE sufech = ? " +
        "  AND sualky = ? " +
        "  AND sunudc = ? " +
        "  AND suesta = '00' " +
        "  AND suorky = 0 " +
        "  AND sudoky = 0 " +
        "  AND sunuho = (" +
        "      SELECT ((LOCATE_IN_STRING(ashors, " +
        "          RIGHT('00' || TRIM(CHAR(INT(SUBSTR(?, 1, 2)) + INT(CURRENT TIMEZONE / 10000))), 2) || SUBSTR(?, 3, 3), -1) - 1) / 10) + 1 " +
        "      FROM ldalse " +
        "      WHERE ? BETWEEN asfein AND asfefi " +
        "        AND asalky = (SELECT alxlky FROM ldalmx WHERE alxcmp4 = ?)" +
        "  ) " +
        "FETCH FIRST ROW ONLY";

    //tsReserve : QUERY_D: Reservar el hueco en LDSEUS a estado '15'
    private static final String SQL_UPDATE_LDSEUS = 
        "UPDATE ldseus SET " +
        "  suesta = '15', " +
        "  suorky = ?, " +
        "  sudoky = ?, " +
        "  suusca = 'TMS', " +
        "  sufeca = CURRENT TIMESTAMP " +
        "WHERE suusky = ?";
    
    
    /**********************************************************************************************************************/
    
    @Override
    public boolean existenDestinosDisponibles(String _rdc, String _orderNumber) throws ExternalSlotsDAOException {
        try {
            Integer count = this.jdbcTemplate.queryForObject(
                SQL_VALIDAR_DESTINOS,
                Integer.class,
                _rdc,
                _orderNumber
            );
            return count != null && count > 0;
        } catch (DataAccessException e) {
            throw new ExternalSlotsDAOException("Error al validar destinos en LDDESE", e.getMessage());
        }
    }
    
    
    @Override
    public Map<String, Object> obtenerDatosValidacionPedido(String orderNumber) throws ExternalSlotsDAOException {
        try {
            List<Map<String, Object>> res = this.jdbcTemplate.query(SQL_VALIDAR_PEDIDO_Y_RESERVA,
                ps -> ps.setString(1, orderNumber),
                (rs, rowNum) -> {
                    Map<String, Object> datos = new HashMap<>();
                    datos.put("ocorky", rs.getLong("OCORKY"));
                    String almacen = rs.getString("ALMACEN_REAL");
                    datos.put("almacenReal", almacen != null ? almacen.trim() : "");
                    datos.put("reservasPrevias", rs.getInt("DOORKY"));
                    return datos;
                }
            );
            return res.isEmpty() ? null : res.get(0);
        } catch (DataAccessException e) {
            throw new ExternalSlotsDAOException("Error al validar pedido en LDORCA/LDALMX/LDDESE", e.getMessage());
        }
    }
    
    @Override
    public List<SlotReqExternDTO> getAllFreeTimeSlots(final String _rdc, final String _dateFrom, final String _dateTo) 
    		throws ExternalSlotsDAOException {
    	try {
    		//Usamos PreparedStatementSetter para obligar al driver a tipar cada parámetro correctamente
            return this.jdbcTemplate.query(SQL_SELECT_ALL_TIME_SLOTS,
            		new PreparedStatementSetter() {
						@Override
						public void setValues(PreparedStatement ps) throws SQLException {
							int i = 1;
	                        ps.setDate(i++, java.sql.Date.valueOf(_dateFrom));
	                        ps.setDate(i++, java.sql.Date.valueOf(_dateTo));
	                        ps.setString(i++, _rdc);
						}
					},
            		//El mapeador que lee el ResultSet
                    (rs, rowNum) -> {
                    	SlotReqExternDTO slotReqEx = new SlotReqExternDTO();
                    	String fechaHora = rs.getString("FECHA_HORA");
                        slotReqEx.setDateTime(fechaHora != null ? fechaHora.trim() : "");
                        slotReqEx.setTogId(rs.getInt("DOCK"));
                        return slotReqEx;
                    }
                );
    	} catch (DataAccessException e) {
            throw new ExternalSlotsDAOException("Error en consulta resumen de slots", e.getMessage());
        }
    }
    
    
    @Override
    public Map<String, Object> buscarSemanaAlmacenKey(String rdc, String orderNumber) throws ExternalSlotsDAOException {
        try {
            List<Map<String, Object>> res = this.jdbcTemplate.query(SQL_SELECT_FROM_LDDESE,
                ps -> {
                    ps.setString(1, rdc);
                    ps.setString(2, orderNumber);
                },
                (rs, rowNum) -> {
                    Map<String, Object> row = new HashMap<>();
                    row.put("dodoky", rs.getLong("dodoky"));
                    row.put("doalky", rs.getLong("doalky"));
                    return row;
                }
            );
            return res.isEmpty() ? null : res.get(0);
        } catch (DataAccessException e) {
            throw new ExternalSlotsDAOException("Error en Query A (buscarSemanaKey)", e.getMessage());
        }
    }

    @Override
    public int actualizarLddese(long ocorky, String deliveryDate, String deliveryTime, int togId, long dodoky) throws ExternalSlotsDAOException {
        try {
            return this.jdbcTemplate.update(SQL_UPDATE_LDDESE, ps -> {
                ps.setLong(1, ocorky);
                ps.setDate(2, java.sql.Date.valueOf(deliveryDate));
                ps.setString(3, deliveryTime);	//Para extraer horas (SUBSTR 1,2)
                ps.setString(4, deliveryTime);	//Para extraer :MM (SUBSTR 3,3)
                ps.setInt(5, togId);
                ps.setLong(6, dodoky);
            });
        } catch (DataAccessException e) {
            throw new ExternalSlotsDAOException("Error en Query B (actualizarLddese)", e.getMessage());
        }
    }

    @Override
    public Long buscarSuuskyDisponible(String deliveryDate, long doalky, int togId, String deliveryTime, String rdc) throws ExternalSlotsDAOException {
        try {
            List<Long> res = this.jdbcTemplate.query(SQL_SELECT_SLOT_LDSEUS,
                ps -> {
                    java.sql.Date sqlDate = java.sql.Date.valueOf(deliveryDate);
                    ps.setDate(1, sqlDate);
                    ps.setLong(2, doalky);
                    ps.setInt(3, togId);
                    ps.setString(4, deliveryTime);
                    ps.setString(5, deliveryTime);
                    ps.setDate(6, sqlDate);
                    ps.setString(7, rdc);
                },
                (rs, rowNum) -> rs.getLong("suusky")
            );
            return res.isEmpty() ? null : res.get(0);
        } catch (DataAccessException e) {
            throw new ExternalSlotsDAOException("Error en Query C (buscarSuuskyDisponible)", e.getMessage());
        }
    }

    @Override
    public int actualizarLdseus(long ocorky, long dodoky, long suusky) throws ExternalSlotsDAOException {
        try {
            return this.jdbcTemplate.update(SQL_UPDATE_LDSEUS, ps -> {
                ps.setLong(1, ocorky);
                ps.setLong(2, dodoky);
                ps.setLong(3, suusky);
            });
        } catch (DataAccessException e) {
            throw new ExternalSlotsDAOException("Error en Query D (actualizarLdseus)", e.getMessage());
        }
    }
    
}

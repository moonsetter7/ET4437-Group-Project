/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package et4437.tictactoe;
import com.tttws.TicTacToeWS;
import com.tttws.TicTacToeWebService;

import java.net.URL;
import javax.xml.namespace.QName;
import jakarta.xml.ws.BindingProvider;

/**
 *
 * @author Kengo
 */
public class WSDLEndpointConfig {
    private static final String DEFAULT_ENDPOINT = "http://localhost:8080/TicTacToeWS/TicTacToeWebService";
    private static final String ENDPOINT_URL = System.getProperty("ttt.endpoint", DEFAULT_ENDPOINT);
    private static final String WSDL_URL = System.getProperty("ttt.wsdl", ENDPOINT_URL + "?wsdl");
    private static final String NAMESPACE = "http://tttws.com/";
    private static final QName SERVICE_NAME = new QName(NAMESPACE, "TicTacToeWebService");
    
    public static TicTacToeWS createProxy() throws Exception{
        URL wsdlLocation = new URL(WSDL_URL);
        
        TicTacToeWebService service = new TicTacToeWebService(wsdlLocation, SERVICE_NAME);
        
        TicTacToeWS proxy = service.getTicTacToeWSPort();
        
        BindingProvider bindingProvider = (BindingProvider) proxy;
        
        bindingProvider.getRequestContext().put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, ENDPOINT_URL);
        
        return proxy;
    }
}

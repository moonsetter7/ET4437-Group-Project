/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package et4437.tictactoe;
import com.tttws.TicTacToeWS;
import com.tttws.TicTacToeWebService;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * This client consumes the tictactoe web service, opening the start window.
 * @author Etho
 */
public class TicTacToeClient {
    
    public TicTacToeClient(){
        TicTacToeWS proxy;
        try {
            proxy = WSDLEndpointConfig.createProxy();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null,
                "Cannot reach the TicTacToe WSDL endpoint\n" + e.getMessage(),
                "Connection error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                new StartWindow(proxy).setVisible(true);
            }
        });
        
    }

    public static void main(String[] args) {
        new TicTacToeClient();
        
        
    }
}

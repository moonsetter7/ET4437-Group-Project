/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package et4437.tictactoe;
import com.tttws.TicTacToeWS;
import com.tttws.TicTacToeWebService;

/**
 *
 * @author Etho
 */
public class TicTacToeClient {

    private static TicTacToeWebService service;
    private static TicTacToeWS proxy;
    
    public TicTacToeClient(){
        service = new TicTacToeWebService();
        proxy = service.getTicTacToeWSPort();
    }

    public static void main(String[] args) {
        
        
        
    }
}

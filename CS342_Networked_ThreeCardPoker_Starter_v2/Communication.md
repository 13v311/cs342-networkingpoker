# Communication Protocol

The communication protocol used between the server and the clients are the one given to us from
the instructions.

### Client messages

| Client message | Meaning |
| --- | --- |
| `JOIN\|Alex` | Join with player name Alex |
| `BET\|10\|5` | Place $10 Ante and $5 Pair Plus |
| `PLAY` | Continue the hand |
| `FOLD` | Fold the hand |
| `NEW_ROUND` | Start another round |
| `QUIT` | Disconnect |

### Server messages

| Server message | Meaning |
| --- | --- |
| `WELCOME\|101` | Assign client identifier |
| `CARDS\|...` | Send player's cards |
| `STATE\|...` | Send game-state update |
| `RESULT\|...` | Send round outcome |
| `ERROR\|...` | Report invalid request |
| `GOODBYE` | Confirm disconnection |
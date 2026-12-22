grammar Policy;
policy : rule_+ EOF ;
rule_  : 'rule' ID 'priority' NUMBER ':' 'when' expr 'then' action ';' ;
expr   : 'not' expr                              # notExpr
       | expr 'and' expr                         # andExpr
       | expr 'or' expr                          # orExpr
       | '(' expr ')'                            # parenExpr
       | field=('moisture'|'temperature') op=('<'|'<='|'>'|'>=') NUMBER  # compare
       ;
action : 'irrigate' NUMBER      # irrigate
       | 'stop'                 # stop
       | 'alert' STRING         # alert
       ;
ID      : [a-zA-Z_] [a-zA-Z0-9_]* ;
NUMBER  : [0-9]+ ('.' [0-9]+)? ;
STRING  : '"' ~["\r\n]* '"' ;
COMMENT : '#' ~[\r\n]* -> skip ;
WS      : [ \t\r\n]+ -> skip ;

-- Учебные пороги v1. Источники описывают шкалы и признаки.
INSERT INTO policy VALUES ('apple-global',1,'App Store','Глобальная шкала','https://developer.apple.com/help/app-store-connect/reference/age-ratings-values-and-definitions/');
INSERT INTO grade VALUES
    ('apple-global',1,0,'4+'),
    ('apple-global',1,1,'9+'),
    ('apple-global',1,2,'13+'),
    ('apple-global',1,3,'16+'),
    ('apple-global',1,4,'18+');
INSERT INTO rating_rule VALUES
    ('apple-global',1,'VIOLENCE','MILD',1),
    ('apple-global',1,'VIOLENCE','STRONG',3),
    ('apple-global',1,'LANGUAGE','MILD',1),
    ('apple-global',1,'LANGUAGE','STRONG',2),
    ('apple-global',1,'FEAR','MILD',1),
    ('apple-global',1,'FEAR','STRONG',2),
    ('apple-global',1,'GAMBLING','MILD',2),
    ('apple-global',1,'GAMBLING','STRONG',4);

INSERT INTO policy VALUES ('google-pegi',1,'Google Play','Регион PEGI','https://pegi.info/index.php/what-do-the-labels-mean');
INSERT INTO grade VALUES
    ('google-pegi',1,0,'3'),
    ('google-pegi',1,1,'7'),
    ('google-pegi',1,2,'12'),
    ('google-pegi',1,3,'16'),
    ('google-pegi',1,4,'18');
INSERT INTO rating_rule VALUES
    ('google-pegi',1,'VIOLENCE','MILD',1),
    ('google-pegi',1,'VIOLENCE','STRONG',3),
    ('google-pegi',1,'LANGUAGE','MILD',2),
    ('google-pegi',1,'LANGUAGE','STRONG',3),
    ('google-pegi',1,'FEAR','MILD',1),
    ('google-pegi',1,'FEAR','STRONG',2),
    ('google-pegi',1,'GAMBLING','MILD',4),
    ('google-pegi',1,'GAMBLING','STRONG',4);

INSERT INTO policy VALUES ('xbox-esrb',1,'Xbox','Регион ESRB','https://www.esrb.org/ratings-guide/');
INSERT INTO grade VALUES
    ('xbox-esrb',1,0,'E'),
    ('xbox-esrb',1,1,'E10+'),
    ('xbox-esrb',1,2,'T'),
    ('xbox-esrb',1,3,'M'),
    ('xbox-esrb',1,4,'AO');
INSERT INTO rating_rule VALUES
    ('xbox-esrb',1,'VIOLENCE','MILD',1),
    ('xbox-esrb',1,'VIOLENCE','STRONG',3),
    ('xbox-esrb',1,'LANGUAGE','MILD',1),
    ('xbox-esrb',1,'LANGUAGE','STRONG',3),
    ('xbox-esrb',1,'FEAR','MILD',1),
    ('xbox-esrb',1,'FEAR','STRONG',2),
    ('xbox-esrb',1,'GAMBLING','MILD',2),
    ('xbox-esrb',1,'GAMBLING','STRONG',4);



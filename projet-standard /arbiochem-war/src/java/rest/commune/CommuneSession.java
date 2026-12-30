package rest.commune;
import javax.servlet.http.HttpSession;
import user.UserEJB;
import historique.MapUtilisateur;
public final class CommuneSession {
    public final String login, nom, role;
    public final int ref;
    public CommuneSession(String login,int ref,String nom,String role){this.login=login;this.ref=ref;this.nom=nom;this.role=role;}
    public static CommuneSession from(HttpSession s){
        if(s==null)return null; Object x=s.getAttribute("commune.session"); if(x instanceof CommuneSession)return (CommuneSession)x;
        Object u=s.getAttribute("u"); if(u instanceof UserEJB)try{MapUtilisateur m=((UserEJB)u).getUser();if(m!=null)return new CommuneSession(m.getLoginuser(),m.getRefuser(),m.getNomuser(),m.getIdrole());}catch(Exception ignored){}
        Object role=s.getAttribute("role"), ref=s.getAttribute("ref");
        if(role!=null&&ref!=null)try{return new CommuneSession(String.valueOf(s.getAttribute("login")),Integer.parseInt(String.valueOf(ref)),String.valueOf(s.getAttribute("nom")),String.valueOf(role));}catch(Exception ignored){}
        return null;
    }
}

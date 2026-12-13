import { createContext, useContext, useState } from 'react';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    const raw = localStorage.getItem('wms_user');
    return raw ? JSON.parse(raw) : null;
  });

  const loginSession = (accessToken, userDto) => {
    localStorage.setItem('wms_token', accessToken);
    localStorage.setItem('wms_user', JSON.stringify(userDto));
    setUser(userDto);
  };

  const logoutSession = () => {
    localStorage.removeItem('wms_token');
    localStorage.removeItem('wms_user');
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, loginSession, logoutSession }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}

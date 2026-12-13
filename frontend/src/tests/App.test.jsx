import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { App } from '../App';

describe('WMS Enterprise Frontend', () => {
  it('renders login screen with all 6 role demo shortcuts', () => {
    render(<App />);
    expect(screen.getByText(/Sign In to WMS Portal/i)).toBeInTheDocument();
    expect(screen.getByText('Super Admin')).toBeInTheDocument();
    expect(screen.getByText('Warehouse Manager')).toBeInTheDocument();
    expect(screen.getByText('Inventory Manager')).toBeInTheDocument();
    expect(screen.getByText('Warehouse Staff')).toBeInTheDocument();
    expect(screen.getByText('Procurement Mgr')).toBeInTheDocument();
    expect(screen.getByText('Sales Manager')).toBeInTheDocument();
  });
});
